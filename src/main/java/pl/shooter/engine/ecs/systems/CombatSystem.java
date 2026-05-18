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
            for (WeaponComponent weapon : inv.weapons) {
                updateWeaponState(weapon, inv, deltaTime);
            }
        }
    }

    private void updateWeaponState(WeaponComponent weapon, InventoryComponent inv, float deltaTime) {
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
        }
    }

    public void handleManualReload(Entity shooter) {
        WeaponComponent weapon = entityManager.getComponent(shooter, WeaponComponent.class);
        InventoryComponent inv = entityManager.getComponent(shooter, InventoryComponent.class);
        if (weapon != null && inv != null) {
            startReload(weapon, inv);
        }
    }

    private void handleShoot(ShootEvent event) {
        Entity shooter = event.shooter;
        MDC.put("playerId", String.valueOf(shooter.getId()));
        try {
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
            logger.debug("Attempting to spawn projectile: {}", projPath);
            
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
                System.out.println("[DEBUG] [CombatSystem] Cannot reload: No compatible ammo found in inventory.");
                return;
            }
        }
        
        int available = inv.getAmmoCount(weapon.activeAmmoId);
        if (available > 0) {
            weapon.isReloading = true;
            weapon.reloadTimer = 0;
            System.out.println("[DEBUG] [CombatSystem] Starting reload for: " + weapon.id + ". AmmoId: " + weapon.activeAmmoId);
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
        System.out.println("[DEBUG] [CombatSystem] Finishing reload. Taking " + take + " rounds from inv. Weapon: " + weapon.id + ". Magazine was: " + weapon.magazineAmmo);
        inv.addAmmo(weapon.activeAmmoId, -take);
        weapon.magazineAmmo += take;
        System.out.println("[DEBUG] [CombatSystem] Finished reload. Magazine is now: " + weapon.magazineAmmo);
    }
}
