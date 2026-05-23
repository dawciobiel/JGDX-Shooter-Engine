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
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.ReloadEvent;
import pl.shooter.engine.events.ShootEvent;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.world.GameMap;

import java.util.List;

/**
 * Handles the logic of combat, weapon firing, reloading, and projectile
 * spawning.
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

    public CombatSystem(EntityManager entityManager, EventBus eventBus, EntityFactory entityFactory,
            ConfigService configService, PrefabService prefabService, GameMap map, RenderingConfig renderingConfig) {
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
            // Skip dead entities
            HealthComponent health = entityManager.getComponent(entity, HealthComponent.class);
            if (health != null && health.isDead) continue;

            InventoryComponent inv = entityManager.getComponent(entity, InventoryComponent.class);
            IntentComponent ic = entityManager.getComponent(entity, IntentComponent.class);

            // 1. Update weapon state (cooldowns, reload)
            for (WeaponComponent weapon : inv.weapons) {
                updateWeaponState(weapon, inv, deltaTime, entity);
            }

            // 2. Process Intentions
            if (ic != null) {
                if (ic.wantsToShoot) {
                    for (WeaponComponent weapon : inv.weapons) {
                        if (weapon.canShoot(totalTime)) {
                            weapon.triggerShoot(totalTime);
                            eventBus.publish(new ShootEvent(entity, ic.targetX, ic.targetY));
                        }
                    }
                }
                if (ic.wantsToMelee) {
                    handleMeleeAttack(entity);
                }
            }
        }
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
                if (weapon.activeAmmoId != null)
                    break;
            }
        }

        if (weapon.isReloading) {
            weapon.reloadTimer += deltaTime;
            if (weapon.reloadTimer >= weapon.reloadTime) {
                finishReload(weapon, inv);
            }
        } else if (weapon.magazineAmmo <= 0) {
            logger.debug("Weapon {} for entity {} is empty. AutoReload: {}", weapon.id, entity.getId(), weapon.autoReload);
            if (weapon.autoReload) {
                startReload(weapon, inv);
            }
        }
    }

    private void handleMeleeAttack(Entity attacker) {
        MeleeTraitComponent melee = entityManager.getComponent(attacker, MeleeTraitComponent.class);
        if (melee == null || (totalTime - melee.lastAttackTime) < melee.cooldown)
            return;

        melee.lastAttackTime = totalTime;
        logger.debug("Entity {} performed melee attack", attacker.getId());

        // Trigger melee attack animation
        AnimationComponent anim = entityManager.getComponent(attacker, AnimationComponent.class);
        if (anim != null) {
            anim.currentState = AnimationComponent.State.MELEE;
            anim.stateTime = 0;
        }

        // Deal damage to valid victims in range
        boolean attackerIsPlayer = entityManager.hasComponent(attacker, PlayerComponent.class);
        boolean attackerIsAI = entityManager.hasComponent(attacker, AIComponent.class);

        TransformComponent tAttacker = entityManager.getComponent(attacker, TransformComponent.class);
        if (tAttacker != null) {
            float range = melee.range;
            List<Entity> candidates = entityManager.getEntitiesWithComponents(HealthComponent.class, TransformComponent.class);
            for (Entity candidate : candidates) {
                if (candidate.getId() == attacker.getId()) continue;

                boolean candIsPlayer = entityManager.hasComponent(candidate, PlayerComponent.class);
                boolean candIsAI = entityManager.hasComponent(candidate, AIComponent.class);

                // AI attacks Player; Player attacks AI
                if ((attackerIsAI && candIsPlayer) || (attackerIsPlayer && candIsAI)) {
                    TransformComponent tCand = entityManager.getComponent(candidate, TransformComponent.class);
                    if (tCand != null) {
                        float dist = Vector2.dst(tAttacker.x, tAttacker.y, tCand.x, tCand.y);
                        if (dist <= range) {
                            // Calculate knockback direction
                            float dx = tCand.x - tAttacker.x;
                            float dy = tCand.y - tAttacker.y;
                            float len = (float) Math.sqrt(dx * dx + dy * dy);
                            float kbX = 0, kbY = 0;
                            if (len > 0) {
                                float kbForce = 150f;
                                kbX = (dx / len) * kbForce;
                                kbY = (dy / len) * kbForce;
                            }

                            // Calculate damage with multiplier
                            float finalDamage = melee.damage;
                            AttackComponent attackerAttack = entityManager.getComponent(attacker, AttackComponent.class);
                            if (attackerAttack != null) {
                                finalDamage *= attackerAttack.damageMultiplier;
                            }

                            // Add DamageRequest to victim
                            entityManager.addComponent(candidate, new DamageRequest(attacker.getId(), (int) finalDamage, kbX, kbY));
                        }
                    }
                }
            }
        }
    }

    private void handleShoot(ShootEvent event) {
        Entity shooter = event.shooter;
        try {
            WeaponComponent weapon = entityManager.getComponent(shooter, WeaponComponent.class);
            InventoryComponent inv = entityManager.getComponent(shooter, InventoryComponent.class);
            ActiveWeaponState activeState = entityManager.getComponent(shooter, ActiveWeaponState.class);

            if (weapon == null || inv == null || activeState == null || weapon.isReloading)
                return;

            boolean infinite = isInfiniteAmmo(shooter);
            AmmoComponent ammo = null;

            if (!infinite) {
                if (activeState.activeAmmoId != null) {
                    for (AmmoComponent a : inv.ammo) {
                        if (a.id.equals(activeState.activeAmmoId)) {
                            ammo = a;
                            break;
                        }
                    }
                }
                if (ammo == null && weapon.allowedAmmoTags != null) {
                    for (String tag : weapon.allowedAmmoTags) {
                        for (AmmoComponent a : inv.ammo) {
                            if (a.tags != null && a.tags.contains(tag)) {
                                ammo = a;
                                activeState.activeAmmoId = a.id;
                                break;
                            }
                        }
                        if (ammo != null)
                            break;
                    }
                }
                if (ammo == null)
                    return;
            }

            // Trigger shoot animation
            AnimationComponent anim = entityManager.getComponent(shooter, AnimationComponent.class);
            if (anim != null) {
                anim.currentState = AnimationComponent.State.SHOOT;
                anim.stateTime = 0;
            }

            eventBus.publish(new BulletFiredEvent(shooter, weapon.shootSound));

            TransformComponent shooterTransform = entityManager.getComponent(shooter, TransformComponent.class);
            if (shooterTransform == null)
                return;

            float baseAngle = MathUtils.atan2(event.targetY - shooterTransform.y, event.targetX - shooterTransform.x)
                    * MathUtils.radiansToDegrees;
            if (entityFactory != null) {
                entityFactory.createShellEjection(shooterTransform.x, shooterTransform.y, baseAngle);
            }

            String projPath = weapon.fireModes.get("primary");
            entityFactory.createProjectile(projPath, shooter, shooterTransform.x, shooterTransform.y, baseAngle);

        } finally {
            MDC.remove("playerId");
        }
    }

    private boolean isInfiniteAmmo(Entity entity) {
        if (configService.getEngineConfig().debug.infiniteAmmo)
            return true;
        PlayerComponent pc = entityManager.getComponent(entity, PlayerComponent.class);
        if (pc != null && pc.infiniteAmmo)
            return true;
        return entityManager.hasComponent(entity, AIComponent.class);
    }

    private void startReload(WeaponComponent weapon, InventoryComponent inv) {
        if (weapon.isReloading)
            return;
        
        logger.debug("Attempting to reload weapon: {} for entity. Magazine: {}, Available: {}", weapon.id, weapon.magazineAmmo, (weapon.activeAmmoId != null ? inv.getAmmoCount(weapon.activeAmmoId) : "null"));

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
                    if (found != null)
                        break;
                }
            }
            if (found != null) {
                logger.debug("Found alternative ammo: {} for weapon: {}", found.id, weapon.id);
                weapon.activeAmmoId = found.id;
            } else {
                logger.debug("No ammo found to reload weapon: {}", weapon.id);
                return;
            }
        }

        int available = inv.getAmmoCount(weapon.activeAmmoId);
        logger.debug("Starting reload for weapon: {}. Ammo available: {}", weapon.id, available);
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
        logger.debug("Finished reload for weapon: {}. Magazine: {}, Reserved: {}", weapon.id, weapon.magazineAmmo, inv.getAmmoCount(weapon.activeAmmoId));
    }

    public void handleManualReload(Entity shooter) {
        WeaponComponent weapon = entityManager.getComponent(shooter, WeaponComponent.class);
        InventoryComponent inv = entityManager.getComponent(shooter, InventoryComponent.class);
        if (weapon != null && inv != null) {
            startReload(weapon, inv);
        }
    }
}
