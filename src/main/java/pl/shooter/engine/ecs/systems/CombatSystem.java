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
import pl.shooter.engine.events.ShootEvent;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.world.GameMap;
import pl.shooter.events.HitEvent;

import java.util.List;

/**
 * Handles the logic of combat, weapon firing, reloading, and projectile spawning.
 * Updated to use new Prefab-based architecture and Ammo Categories.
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
        if (weapon.isReloading) {
            weapon.reloadTimer += deltaTime;
            if (weapon.reloadTimer >= weapon.reloadTime) {
                finishReload(weapon, inv);
            }
        } else if (weapon.magazineAmmo <= 0 && weapon.magazineSize > 0) {
            // Auto-reload if empty
            startReload(weapon, inv);
        }
    }

    private void handleShoot(ShootEvent event) {
        Entity shooter = event.shooter;
        MDC.put("playerId", String.valueOf(shooter.getId()));
        try {
            WeaponComponent weapon = entityManager.getComponent(shooter, WeaponComponent.class);
            InventoryComponent inv = entityManager.getComponent(shooter, InventoryComponent.class);

            AmmoComponent ammo = null;
            if (inv != null && weapon != null && weapon.allowedAmmoCategories != null) {
                logger.debug("Szukam amunicji dla kategorii: {}", weapon.allowedAmmoCategories);
                for (String category : weapon.allowedAmmoCategories) {
                    ammo = inv.getAmmoByCategory(category, prefabService, mapper);
                    if (ammo != null) {
                        logger.debug("Znaleziono amunicję: {} dla kategorii: {}", ammo.id, category);
                        break;
                    } else {
                        logger.debug("Nie znaleziono amunicji w inv dla kategorii: {}", category);
                    }
                }
            } else {
                logger.warn("Inv lub Weapon są NULL lub brak kategorii!");
            }

            weapon.activeAmmo = ammo;
            logger.debug("Broń: {}, ostatecznie activeAmmo: {}", 
                               (weapon != null ? weapon.id : "NULL"), 
                               (weapon != null && weapon.activeAmmo != null ? weapon.activeAmmo.id : "NULL"));

            if (weapon == null || weapon.isReloading) return;
            TransformComponent shooterTransform = entityManager.getComponent(shooter, TransformComponent.class);
            if (shooterTransform == null) return;
            if (totalTime - weapon.lastShotTime < weapon.fireRate) return;

            boolean infinite = isInfiniteAmmo(shooter);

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
            }

            // Audio and Shells
            eventBus.publish(new BulletFiredEvent(shooter, weapon.shootSound));
            
            float baseAngle = MathUtils.atan2(event.targetY - shooterTransform.y, event.targetX - shooterTransform.x) * MathUtils.radiansToDegrees;
            if (entityFactory != null) {
                 entityFactory.createShellEjection(shooterTransform.x, shooterTransform.y, baseAngle);
            }

            // Spawn Projectiles based on current AmmoComponent
            if (ammo != null) {
                logger.debug("Attempting to spawn projectile: {}", ammo.projectilePrefabPath);
                for (int i = 0; i < ammo.projectilesPerUnit; i++) {
                    float finalAngle = baseAngle;
                    float currentSpread = weapon.spread * ammo.spreadMultiplier;
                    if (currentSpread > 0) {
                        finalAngle += MathUtils.random(-currentSpread, currentSpread);
                    }
                    Entity proj = entityFactory.createProjectile(ammo.projectilePrefabPath, shooter, shooterTransform.x, shooterTransform.y, finalAngle);
                    if (proj == null) {
                        logger.error("FAILED to spawn projectile with path: {}", ammo.projectilePrefabPath);
                    }
                }
            } else {
                logger.error("Weapon fired without activeAmmo: {}", weapon.name);
            }
        } finally {
            MDC.remove("playerId");
        }
    }

    private boolean isInfiniteAmmo(Entity entity) {
        if (configService.getEngineConfig().debug.infiniteAmmo) return true;
        PlayerComponent pc = entityManager.getComponent(entity, PlayerComponent.class);
        return pc != null && pc.infiniteAmmo;
    }

    private void startReload(WeaponComponent weapon, InventoryComponent inv) {
        if (weapon.isReloading || weapon.activeAmmo == null) return;
        
        int available = inv.getAmmoCount(weapon.activeAmmo.id);
        if (available > 0) {
            weapon.isReloading = true;
            weapon.reloadTimer = 0;
            eventBus.publish(new BulletFiredEvent(null, weapon.reloadSound));
        }
    }

    private void finishReload(WeaponComponent weapon, InventoryComponent inv) {
        weapon.isReloading = false;
        weapon.reloadTimer = 0;
        int available = inv.getAmmoCount(weapon.activeAmmo.id);
        int needed = weapon.magazineSize - weapon.magazineAmmo;
        int take = Math.min(available, needed);
        inv.addAmmo(weapon.activeAmmo.id, -take);
        weapon.magazineAmmo += take;
    }
}
