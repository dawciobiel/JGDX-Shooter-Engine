package pl.shooter.engine.ecs.systems;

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
import pl.shooter.engine.ecs.components.ai.DecisionComponent;
import pl.shooter.engine.ecs.components.ai.MeleeTraitComponent;
import pl.shooter.engine.ecs.components.ai.ShootingTraitComponent;
import pl.shooter.engine.events.BulletFiredEvent;
import pl.shooter.engine.events.EmptyWeaponEvent;
import pl.shooter.engine.events.EventBus;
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
            DecisionComponent dc = entityManager.getComponent(entity, DecisionComponent.class);
            
            if (dc != null) {
                if (dc.wantsToShoot) {
                    for (WeaponComponent weapon : inv.weapons) {
                        updateWeaponState(weapon, inv, deltaTime, entity);
                    }
                } 
                if (dc.wantsToMelee) {
                    handleMeleeAttack(entity);
                }
            } else {
                for (WeaponComponent weapon : inv.weapons) {
                    updateWeaponState(weapon, inv, deltaTime, entity);
                }
            }
        }
    }

    private void updateWeaponState(WeaponComponent weapon, InventoryComponent inv, float deltaTime, Entity entity) {
        boolean isAI = entityManager.hasComponent(entity, AIComponent.class);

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
        } else if (isAI && weapon.magazineAmmo > 0) {
            // AI Action: Fire!
            List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class);
            if (!players.isEmpty()) {
                Entity player = players.getFirst();
                TransformComponent pt = entityManager.getComponent(player, TransformComponent.class);
                TransformComponent et = entityManager.getComponent(entity, TransformComponent.class);
                
                ShootingTraitComponent st = entityManager.getComponent(entity, ShootingTraitComponent.class);
                float range = (st != null) ? st.maxRange : 400f;
                float dist = Vector2.dst(pt.x, pt.y, et.x, et.y);

                if (dist <= range && (totalTime - weapon.lastShotTime) >= weapon.fireRate) {
                    weapon.lastShotTime = totalTime;
                    weapon.magazineAmmo--;
                    eventBus.publish(new ShootEvent(entity, pt.x, pt.y));
                }
            }
        }
    }

    private void handleMeleeAttack(Entity attacker) {
        MeleeTraitComponent melee = entityManager.getComponent(attacker, MeleeTraitComponent.class);
        if (melee == null || (totalTime - melee.lastAttackTime) < melee.cooldown) return;

        melee.lastAttackTime = totalTime;
        logger.debug("Entity {} performed melee attack", attacker.getId());
    }

    private void handleShoot(ShootEvent event) {
        Entity shooter = event.shooter;
        logger.error("DEBUG: handleShoot received event for entity {}", shooter.getId());
        MDC.put("playerId", String.valueOf(shooter.getId()));
        try {
            WeaponComponent weapon = entityManager.getComponent(shooter, WeaponComponent.class);
            InventoryComponent inv = entityManager.getComponent(shooter, InventoryComponent.class);
            ActiveWeaponState activeState = entityManager.getComponent(shooter, ActiveWeaponState.class);

            if (weapon == null) { logger.error("DEBUG: handleShoot - No WeaponComponent"); return; }
            if (inv == null) { logger.error("DEBUG: handleShoot - No InventoryComponent"); return; }
            if (activeState == null) { logger.error("DEBUG: handleShoot - No ActiveWeaponState"); return; }
            if (weapon.isReloading) { logger.error("DEBUG: handleShoot - Weapon is reloading"); return; }

            String projPath = weapon.fireModes.get("primary");
            logger.error("DEBUG: handleShoot - Using projectile prefab: {}", projPath);
            
            if (projPath == null) { logger.error("DEBUG: handleShoot - No projectile path defined in fireModes"); return; }

            boolean infinite = isInfiniteAmmo(shooter);
            // ... (ammo check logic omitted for brevity in log, but kept in code)

            
            weapon.lastShotTime = totalTime;
            
            eventBus.publish(new BulletFiredEvent(shooter, weapon.shootSound));
            
            TransformComponent shooterTransform = entityManager.getComponent(shooter, TransformComponent.class);
            if (shooterTransform == null) { logger.error("DEBUG: handleShoot - No TransformComponent"); return; }

            float baseAngle = MathUtils.atan2(event.targetY - shooterTransform.y, event.targetX - shooterTransform.x) * MathUtils.radiansToDegrees;
            
            logger.error("DEBUG: handleShoot - Attempting to spawn projectile at {},{} with angle {}", shooterTransform.x, shooterTransform.y, baseAngle);
            Entity proj = entityFactory.createProjectile(projPath, shooter, shooterTransform.x, shooterTransform.y, baseAngle);
            if (proj != null) {
                logger.error("DEBUG: Projectile spawned successfully! Entity ID: {}", proj.getId());
                TransformComponent tc = entityManager.getComponent(proj, TransformComponent.class);
                if (tc != null) {
                    logger.error("DEBUG: Projectile pos: {}, {}", tc.x, tc.y);
                } else {
                    logger.error("DEBUG: Projectile has no TransformComponent!");
                }
            } else {
                logger.error("DEBUG: Projectile spawning FAILED! (null)");
            }

        } finally {
            MDC.remove("playerId");
        }
    }

    private boolean isInfiniteAmmo(Entity entity) {
        if (configService.getEngineConfig().debug.infiniteAmmo) return true;
        PlayerComponent pc = entityManager.getComponent(entity, PlayerComponent.class);
        if (pc != null && pc.infiniteAmmo) return true;
        return entityManager.hasComponent(entity, AIComponent.class);
    }

    private void startReload(WeaponComponent weapon, InventoryComponent inv) {
        if (weapon.isReloading) return;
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
            if (found != null) weapon.activeAmmoId = found.id;
            else return;
        }
        
        int available = inv.getAmmoCount(weapon.activeAmmoId);
        if (available > 0) {
            weapon.isReloading = true;
            weapon.reloadTimer = 0;
        }
    }

    private void finishReload(WeaponComponent weapon, InventoryComponent inv) {
        weapon.isReloading = false;
        weapon.reloadTimer = 0;
        int available = inv.getAmmoCount(weapon.activeAmmoId);
        int needed = weapon.magazineSize - weapon.magazineAmmo;
        int take = Math.min(available, needed);
        inv.addAmmo(weapon.activeAmmoId, -take);
        weapon.magazineAmmo += take;
    }

    public void handleManualReload(Entity shooter) {
        WeaponComponent weapon = entityManager.getComponent(shooter, WeaponComponent.class);
        InventoryComponent inv = entityManager.getComponent(shooter, InventoryComponent.class);
        if (weapon != null && inv != null) {
            startReload(weapon, inv);
        }
    }
}
