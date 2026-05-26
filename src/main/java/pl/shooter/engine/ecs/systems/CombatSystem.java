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
                    WeaponComponent activeWeapon = inv.getActiveWeapon();
                    if (activeWeapon != null && activeWeapon.canShoot(totalTime)) {
                        activeWeapon.triggerShoot(totalTime);
                        eventBus.publish(new ShootEvent(entity, ic.targetX, ic.targetY));
                    }
                }
                if (ic.wantsToMelee) {
                    handleMeleeAttack(entity);
                }
            }
        }
    }

    private void updateWeaponState(WeaponComponent weapon, InventoryComponent inv, float deltaTime, Entity entity) {
        WeaponStateComponent ws = entityManager.getComponent(entity, WeaponStateComponent.class);
        if (ws == null) {
            ws = new WeaponStateComponent(weapon.magazineAmmo, inv.getAmmoCount(weapon.activeAmmoId));
            entityManager.addComponent(entity, ws);
        }

        // Sync local state
        ws.magazineAmmo = weapon.magazineAmmo;
        ws.reserveAmmo = inv.getAmmoCount(weapon.activeAmmoId);
        ws.isReloading = weapon.isReloading;
        ws.reloadTimer = weapon.reloadTimer;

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
        WeaponComponent weapon = entityManager.getComponent(shooter, WeaponComponent.class);
        InventoryComponent inv = entityManager.getComponent(shooter, InventoryComponent.class);
        ActiveWeaponState activeState = entityManager.getComponent(shooter, ActiveWeaponState.class);

        if (weapon == null || inv == null || activeState == null || weapon.isReloading)
            return;

        // Perform shoot based on weapon type
        switch (weapon.attackType) {
            case PROJECTILE -> fireProjectile(shooter, event, weapon, inv, activeState);
            case RAYCAST -> fireRaycast(shooter, event, weapon, inv, activeState);
            case CONTINUOUS -> fireContinuous(shooter, event, weapon, inv, activeState);
        }
    }

    private void fireProjectile(Entity shooter, ShootEvent event, WeaponComponent weapon, InventoryComponent inv, ActiveWeaponState activeState) {
        // Trigger shoot animation
        AnimationComponent anim = entityManager.getComponent(shooter, AnimationComponent.class);
        if (anim != null) {
            anim.currentState = AnimationComponent.State.SHOOT;
            anim.stateTime = 0;
        }

        eventBus.publish(new pl.shooter.engine.events.BulletFiredEvent(shooter, weapon.shootSound, weapon.muzzleFlashParticle));

        String projPath = weapon.fireModes.get("primary");
        TransformComponent shooterTransform = entityManager.getComponent(shooter, TransformComponent.class);
        float baseAngle = MathUtils.atan2(event.targetY - shooterTransform.y, event.targetX - shooterTransform.x)
                * MathUtils.radiansToDegrees;
        float muzzleX = (weapon.muzzleOffset != null) ? weapon.muzzleOffset.getOrDefault("x", 0f) : 0f;
        float muzzleY = (weapon.muzzleOffset != null) ? weapon.muzzleOffset.getOrDefault("y", 0f) : 0f;
        
        entityFactory.createProjectile(projPath, shooter, shooterTransform.x, shooterTransform.y, baseAngle);
        entityFactory.createMuzzleFlash(shooter, muzzleX, muzzleY);
    }

    private void fireRaycast(Entity shooter, ShootEvent event, WeaponComponent weapon, InventoryComponent inv, ActiveWeaponState activeState) {
        TransformComponent shooterTransform = entityManager.getComponent(shooter, TransformComponent.class);
        if (shooterTransform == null) return;

        float startX = shooterTransform.x;
        float startY = shooterTransform.y;
        float endX = event.targetX;
        float endY = event.targetY;

        // Perform raycast
        Entity hitEntity = performRaycast(startX, startY, endX, endY, shooter, weapon.maxRange);
        
        if (hitEntity != null) {
            float damage = weapon.fireModes.get("damage") != null ? Float.parseFloat(weapon.fireModes.get("damage")) : 10f;
            entityManager.addComponent(hitEntity, new DamageRequest(shooter.getId(), (int)damage));
        }

        // Publish event for visual effect
        String color = weapon.fireModes.get("laserColor") != null ? weapon.fireModes.get("laserColor") : "#FF0000";
        eventBus.publish(new pl.shooter.engine.events.RaycastEvent(startX, startY, endX, endY, weapon.shootSound, color));
    }

    private Entity performRaycast(float x1, float y1, float x2, float y2, Entity shooter, float maxRange) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        
        // Cap raycast distance to weapon's maxRange
        if (dist > maxRange) {
            float ratio = maxRange / dist;
            x2 = x1 + dx * ratio;
            y2 = y1 + dy * ratio;
            dist = maxRange;
        }

        int steps = (int) (dist / 4f); // Finer step for raycast
        for (int i = 1; i <= steps; i++) {
            float tx = x1 + (x2 - x1) * i / steps;
            float ty = y1 + (y2 - y1) * i / steps;
            
            // Check wall collision
            if (map != null && !map.isWalkable(tx, ty)) return null;

            // Check entity collision
            for (Entity entity : entityManager.getEntitiesWithComponents(TransformComponent.class, ColliderComponent.class)) {
                if (entity.equals(shooter)) continue;
                TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
                ColliderComponent c = entityManager.getComponent(entity, ColliderComponent.class);
                if (Vector2.dst(tx, ty, t.x, t.y) < c.radius) {
                    // Only target Enemies if player fires, or Players if enemy fires
                    boolean isEnemy = entityManager.hasComponent(entity, AIComponent.class);
                    boolean isPlayer = entityManager.hasComponent(entity, PlayerComponent.class);
                    boolean shooterIsPlayer = entityManager.hasComponent(shooter, PlayerComponent.class);

                    if ((shooterIsPlayer && isEnemy) || (!shooterIsPlayer && isPlayer)) {
                        return entity;
                    }
                }
            }
        }
        return null;
    }

    private void fireContinuous(Entity shooter, ShootEvent event, WeaponComponent weapon, InventoryComponent inv, ActiveWeaponState activeState) {
        // Implementation for CONTINUOUS (e.g. Beam)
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
                weapon.activeAmmoId = found.id;
            } else {
                return;
            }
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
            // Check if we have spare ammo, only trigger reload if possible
            if (weapon.activeAmmoId != null && inv.getAmmoCount(weapon.activeAmmoId) > 0) {
                startReload(weapon, inv);
            }
        }
    }
}
