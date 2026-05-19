package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.MDC;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.RenderingConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.events.BulletFiredEvent;
import pl.shooter.engine.events.EmptyWeaponEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.ecs.components.ai.DecisionComponent;
import pl.shooter.engine.ecs.components.ai.MeleeTraitComponent;
import pl.shooter.engine.ecs.components.ai.ShootingTraitComponent;
import pl.shooter.engine.events.ReloadEvent;
import pl.shooter.engine.events.ShootEvent;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.world.GameMap;

import java.util.List;

/**
 * Handles the logic of combat, weapon firing, reloading, and projectile spawning.
 */
public class CombatSystem extends GameSystem {
    private static final Logger logger = EngineLoggers.COMBAT;
    private final EventBus eventBus;
    private final EntityFactory entityFactory;
    private final ConfigService configService;
    private final PrefabService prefabService;
    private final ObjectMapper mapper;
    private final GameMap map;
    private final RenderingConfig renderingConfig;
    private float totalTime = 0;

    public CombatSystem(EntityManager entityManager, EventBus eventBus, EntityFactory entityFactory, ConfigService configService, PrefabService prefabService, GameMap map, RenderingConfig renderingConfig) {
        super(entityManager);
        this.eventBus = eventBus;
        this.entityFactory = entityFactory;
        this.configService = configService;
        this.prefabService = prefabService;
        this.mapper = JsonService.getMapper();
        this.map = map;
        this.renderingConfig = renderingConfig;
        eventBus.subscribe(ShootEvent.class, this::handleShoot);
        eventBus.subscribe(ReloadEvent.class, this::handleReloadEvent);
    }

    private void handleReloadEvent(ReloadEvent event) {
        handleManualReload(event.shooter);
    }

    @Override
    public void update(float deltaTime) {
        totalTime += deltaTime;
        for (Entity entity : entityManager.getEntitiesWithComponents(InventoryComponent.class)) {
            InventoryComponent inv = entityManager.getComponent(entity, InventoryComponent.class);
            // Check DecisionComponent if it exists (AI logic)
            DecisionComponent dc = entityManager.getComponent(entity, DecisionComponent.class);
            ShootingTraitComponent st = entityManager.getComponent(entity, ShootingTraitComponent.class);

            boolean shouldShoot = false;
            if (st != null) {
                List<Entity> players = entityManager.getEntitiesWithComponents(pl.shooter.engine.ecs.components.PlayerComponent.class, TransformComponent.class);
                logger.debug("DEBUG: Players found: {}", players.size());
                if (!players.isEmpty()) {
                    Entity player = players.getFirst();
                    TransformComponent pt = entityManager.getComponent(player, TransformComponent.class);
                    TransformComponent et = entityManager.getComponent(entity, TransformComponent.class);
                    float dist = (float) Math.sqrt(Math.pow(pt.x - et.x, 2) + Math.pow(pt.y - et.y, 2));
                    
                    logger.debug("DEBUG: Entity {} vs Player dist: {}", entity.getId(), dist);

                    if (dist <= st.maxRange && dist >= st.minRange) {
                        shouldShoot = true;
                    }
                }
            }

            if (shouldShoot) {
                for (WeaponComponent weapon : inv.weapons) {
                    updateWeaponState(weapon, inv, deltaTime, entity);
                }
            } else if (dc != null && dc.activeActionType.equals("MELEE")) {
                handleMeleeAttack(entity);
            }
        }
    }

    private void handleMeleeAttack(Entity attacker) {
        MeleeTraitComponent melee = entityManager.getComponent(attacker, MeleeTraitComponent.class);
        if (melee == null || (totalTime - melee.lastAttackTime) < melee.cooldown) return;

        melee.lastAttackTime = totalTime;
        // Logic for melee hit detection will go here
        logger.debug("Entity {} performed melee attack", attacker.getId());
    }

    private void updateWeaponState(WeaponComponent weapon, InventoryComponent inv, float deltaTime, Entity entity) {
        // Auto-initialize activeAmmoId if null
        if (weapon.activeAmmoId == null && weapon.allowedAmmoTags != null) {
            for (String tag : weapon.allowedAmmoTags) {
                for (AmmoComponent a : inv.ammo) {
                    if (a.tags != null && a.tags.contains(tag) && inv.getAmmoCount(a.id) > 0) {
                        weapon.activeAmmoId = a.id;
                        break;
                    }
                }
                if (weapon.activeAmmoId != null) break;
            }
        }

        if (weapon.isReloading) {
            weapon.reloadTimer += deltaTime;
            if (weapon.reloadTimer >= weapon.reloadTime) {
                finishReload(weapon, inv);
            }
        } else if (weapon.magazineAmmo <= 0 && weapon.magazineSize > 0) {
            if (weapon.autoReload) {
                startReload(weapon, inv);
            }
        } else if (weapon.magazineAmmo > 0) {
            // AI Auto-fire logic
            if (entityManager.hasComponent(entity, pl.shooter.engine.ecs.components.AIComponent.class)) {
                 // Simple AI shooting logic: always try to shoot at player if activeActionType == SHOOT
                 List<Entity> players = entityManager.getEntitiesWithComponents(pl.shooter.engine.ecs.components.PlayerComponent.class, TransformComponent.class);
                 if (!players.isEmpty()) {
                     Entity player = players.getFirst();
                     TransformComponent pt = entityManager.getComponent(player, TransformComponent.class);
                     TransformComponent et = entityManager.getComponent(entity, TransformComponent.class);
                     float dist = (float) Math.sqrt(Math.pow(pt.x - et.x, 2) + Math.pow(pt.y - et.y, 2));

                     ShootingTraitComponent st = entityManager.getComponent(entity, ShootingTraitComponent.class);
                     float range = (st != null) ? st.maxRange : 400f;
                     
                     logger.debug("Entity {} firing check: dist={}, st={}, range={}", entity.getId(), dist, (st != null), range);

                     if (dist <= range) {
                        logger.debug("Entity {} firing at player. Distance: {}", entity.getId(), dist);
                        eventBus.publish(new ShootEvent(entity, pt.x, pt.y));
                     }
                 }
            }
        }
    }

    public void handleManualReload(Entity shooter) {
        // Only reload if AI decision allows or if it's a player
        DecisionComponent dc = entityManager.getComponent(shooter, DecisionComponent.class);
        if (dc != null && !entityManager.hasComponent(shooter, PlayerComponent.class)) {
            // Simplified: AI reloads whenever magazine is empty
        }

        WeaponComponent weapon = entityManager.getComponent(shooter, WeaponComponent.class);
        InventoryComponent inv = entityManager.getComponent(shooter, InventoryComponent.class);
        if (weapon != null && inv != null) {
            startReload(weapon, inv);
        }
    }

    private void handleShoot(ShootEvent event) {
        Entity shooter = event.shooter;
        MDC.put("playerId", String.valueOf(shooter.getId()));
        try {logger.warn("!!! ATTEMPTING TO SPAWN PROJECTILE FOR ENTITY: {}", shooter.getId());
            WeaponComponent weapon = entityManager.getComponent(shooter, WeaponComponent.class);
            InventoryComponent inv = entityManager.getComponent(shooter, InventoryComponent.class);
            ActiveWeaponState activeState = entityManager.getComponent(shooter, ActiveWeaponState.class);

            if (weapon == null || inv == null || activeState == null || weapon.isReloading) return;

            boolean infinite = isInfiniteAmmo(shooter);
            AmmoComponent ammo = null;

            if (!infinite) {
                // 1. Resolve active ammo from inventory using state ID
                if (activeState.activeAmmoId != null) {
                    for (AmmoComponent a : inv.ammo) {
                        if (a.id.equals(activeState.activeAmmoId)) {
                            ammo = a;
                            break;
                        }
                    }
                }

                // Fallback: Try to find matching ammo by tags
                if (ammo == null && weapon.allowedAmmoTags != null) {
                    for (String tag : weapon.allowedAmmoTags) {
                        for (AmmoComponent a : inv.ammo) {
                            if (a.tags != null && a.tags.contains(tag)) {
                                ammo = a;
                                activeState.activeAmmoId = a.id;
                                break;
                            }
                        }
                        if (ammo != null) break;
                    }
                }

                if (ammo == null) {
                    logger.error("Weapon fired without activeAmmo: {}", weapon.name);
                    return;
                }
            }

            if (totalTime - weapon.lastShotTime < weapon.fireRate) return;
            
            // Check ammo
            if (!infinite && weapon.magazineAmmo <= 0 && weapon.magazineSize > 0) {
                eventBus.publish(new EmptyWeaponEvent(shooter));
                weapon.lastShotTime = totalTime; 
                return;
            }

            // --- Execute Shot ---
            weapon.lastShotTime = totalTime;
            if (!infinite && weapon.magazineSize > 0) {
                weapon.magazineAmmo--;
                if (weapon.magazineAmmo <= 0) {
                    // Automatically search for next ammo if empty
                    activeState.activeAmmoId = null;
                }
            }

            // Audio and Shells
            eventBus.publish(new BulletFiredEvent(shooter, weapon.shootSound));
            
            TransformComponent shooterTransform = entityManager.getComponent(shooter, TransformComponent.class);
            if (shooterTransform == null) return;

            float baseAngle = MathUtils.atan2(event.targetY - shooterTransform.y, event.targetX - shooterTransform.x) * MathUtils.radiansToDegrees;
            if (entityFactory != null) {
                 entityFactory.createShellEjection(shooterTransform.x, shooterTransform.y, baseAngle);
            }

            // Spawn Projectiles based on fireModes
            String projPath = weapon.fireModes.get("primary");
            logger.error("!!! ATTEMPTING TO SPAWN PROJECTILE FOR ENTITY: {} at path: {}", shooter.getId(), projPath);
            
            Entity proj = entityFactory.createProjectile(projPath, shooter, shooterTransform.x, shooterTransform.y, baseAngle);
            if (proj == null) {
                logger.error("FAILED to spawn projectile with path: {}", projPath);
            }

        } finally {
            MDC.remove("playerId");
        }
    }

    private boolean isInfiniteAmmo(Entity entity) {
        if (configService.getEngineConfig().debug.infiniteAmmo) return true;
        
        // Players can have infinite ammo flag
        PlayerComponent pc = entityManager.getComponent(entity, PlayerComponent.class);
        if (pc != null && pc.infiniteAmmo) return true;
        
        // AI entities have infinite ammo for simplicity
        return entityManager.hasComponent(entity, AIComponent.class);
    }

    private void startReload(WeaponComponent weapon, InventoryComponent inv) {
        if (weapon.isReloading) return;
        
        // If activeAmmoId is null or missing in inventory, try to resolve it from tags
        if (weapon.activeAmmoId == null || inv.getAmmoCount(weapon.activeAmmoId) == 0) {
            AmmoComponent found = null;
            if (weapon.allowedAmmoTags != null) {
                for (String tag : weapon.allowedAmmoTags) {
                    for (AmmoComponent a : inv.ammo) {
                        if (a.tags != null && a.tags.contains(tag) && inv.getAmmoCount(a.id) > 0) {
                            found = a;
                            break;
                        }
                    }
                    if (found != null) break;
                }
            }
            if (found != null) {
                weapon.activeAmmoId = found.id;
            } else {
                logger.debug("Cannot reload: No compatible ammo found in inventory.");
                return;
            }
        }
        
        int available = inv.getAmmoCount(weapon.activeAmmoId);
        if (available > 0) {
            weapon.isReloading = true;
            weapon.reloadTimer = 0;
            logger.debug("Starting reload for: {}. AmmoId: {}", weapon.id, weapon.activeAmmoId);
        }
    }

    private boolean hasMatchingTag(List<String> weaponTags, List<String> ammoTags) {
        if (weaponTags == null || ammoTags == null) return false;
        for (String tag : weaponTags) {
            if (ammoTags.contains(tag)) return true;
        }
        return false;
    }

    private void finishReload(WeaponComponent weapon, InventoryComponent inv) {
        weapon.isReloading = false;
        weapon.reloadTimer = 0;
        int available = inv.getAmmoCount(weapon.activeAmmoId);
        int needed = weapon.magazineSize - weapon.magazineAmmo;
        int take = Math.min(available, needed);
        logger.debug("Finishing reload. Taking {} rounds from inv. Weapon: {}. Magazine was: {}", take, weapon.id, weapon.magazineAmmo);
        inv.addAmmo(weapon.activeAmmoId, -take);
        weapon.magazineAmmo += take;
        logger.debug("Finished reload. Magazine is now: {}", weapon.magazineAmmo);
    }
}
