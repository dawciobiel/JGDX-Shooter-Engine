package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.world.GameMap;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.events.HitNotificationEvent;

import java.util.List;

/**
 * Handles physical collisions between entities.
 * Includes safety checks for entity lifecycle.
 */
public class CollisionSystem extends GameSystem {
    private final EventBus eventBus;
    private final EntityFactory entityFactory;
    private final ConfigService configService;
    private GameMap map;

    public CollisionSystem(EntityManager entityManager, EventBus eventBus, EntityFactory entityFactory, ConfigService configService) {
        super(entityManager);
        this.eventBus = eventBus;
        this.entityFactory = entityFactory;
        this.configService = configService;
    }

    public void setMap(GameMap map) {
        this.map = map;
    }
@Override
public void update(float deltaTime) {
    List<Entity> collidables = entityManager.getEntitiesWithComponents(TransformComponent.class, ColliderComponent.class);

    for (int i = 0; i < collidables.size(); i++) {
        Entity e1 = collidables.get(i);
        if (!entityManager.isValid(e1)) continue;

        // --- Check Map Collisions for Projectiles ---
        if (entityManager.hasComponent(e1, ProjectileComponent.class)) {
            TransformComponent t1 = entityManager.getComponent(e1, TransformComponent.class);
            if (map != null) {
                boolean walkable = map.isWalkable(t1.x, t1.y);
                if (!walkable) {
                    // ... (reszta logiki)
                        entityFactory.createBulletHoleDecal(t1.x, t1.y);
                        entityManager.addComponent(e1, new DamageRequest(e1.getId(), DamageSystem.FATAL_DAMAGE));
                        continue;
                    }
                }
            }

            for (int j = i + 1; j < collidables.size(); j++) {
                Entity e2 = collidables.get(j);
                if (!entityManager.isValid(e2)) continue;

                handleCollision(e1, e2);
                if (!entityManager.isValid(e1)) break;
            }
        }
    }
// ... rest of the file

    private void handleCollision(Entity e1, Entity e2) {
        // --- Ghost AI: Ignore collisions between two AI units ---
        if (entityManager.hasComponent(e1, AIComponent.class) && entityManager.hasComponent(e2, AIComponent.class)) {
            return;
        }

        // --- Ignore Triggers for Projectiles ---
        if ((entityManager.hasComponent(e1, TriggerComponent.class) && entityManager.hasComponent(e2, ProjectileComponent.class)) ||
            (entityManager.hasComponent(e2, TriggerComponent.class) && entityManager.hasComponent(e1, ProjectileComponent.class))) {
            return;
        }

        TransformComponent t1 = entityManager.getComponent(e1, TransformComponent.class);
        ColliderComponent c1 = entityManager.getComponent(e1, ColliderComponent.class);
        TransformComponent t2 = entityManager.getComponent(e2, TransformComponent.class);
        ColliderComponent c2 = entityManager.getComponent(e2, ColliderComponent.class);

        if (t1 == null || c1 == null || t2 == null || c2 == null) return;

        float dist = Vector2.dst(t1.x, t1.y, t2.x, t2.y);
        float minDist = c1.radius + c2.radius;

        if (dist < minDist) {
            // Bidirectional Projectile interactions
            if (entityManager.hasComponent(e1, ProjectileComponent.class)) {
                handleProjectileHit(e1, e2);
            }
            
            if (entityManager.isValid(e1) && entityManager.hasComponent(e2, ProjectileComponent.class)) {
                handleProjectileHit(e2, e1);
            }

            // Case B: Pickup (Check both directions)
            if (entityManager.isValid(e1) && entityManager.isValid(e2)) {
                if (entityManager.hasComponent(e1, AmmoPickupComponent.class) && entityManager.hasComponent(e2, PlayerComponent.class)) {
                    handleAmmoPickup(e1, e2);
                } else if (entityManager.hasComponent(e2, AmmoPickupComponent.class) && entityManager.hasComponent(e1, PlayerComponent.class)) {
                    handleAmmoPickup(e2, e1);
                }
            }

            // Case C: Physical Push/Wall Separation
            if (entityManager.isValid(e1) && entityManager.isValid(e2)) {
                resolvePush(e1, e2, t1, c1, t2, c2);
            }
        }
    }

    private void handleProjectileHit(Entity projectile, Entity victim) {
        ProjectileComponent pc = entityManager.getComponent(projectile, ProjectileComponent.class);
        if (pc == null || victim.getId() == pc.ownerId || pc.hasImpacted) return;

        Entity attacker = entityManager.getEntityById(pc.ownerId);
        if (attacker != null) {
            eventBus.publish(new HitNotificationEvent(attacker, victim));
        }

        // --- Team Check for Damage ---
        boolean attackerIsPlayer = attacker != null && entityManager.hasComponent(attacker, PlayerComponent.class);
        boolean victimIsPlayer = entityManager.hasComponent(victim, PlayerComponent.class);
        boolean attackerIsAI = attacker != null && entityManager.hasComponent(attacker, AIComponent.class);
        boolean victimIsAI = entityManager.hasComponent(victim, AIComponent.class);
        
        boolean isFriendly = (attackerIsPlayer && victimIsPlayer) || (attackerIsAI && victimIsAI);
        boolean friendlyFireEnabled = configService != null && configService.getGameplayConfig().friendlyFire;
        
        // Only deal damage if it is not friendly fire or friendly fire is enabled
        boolean shouldDealDamage = !isFriendly || friendlyFireEnabled;

        // Calculate knockback direction and force
        float kbX = 0, kbY = 0;
        VelocityComponent projVel = entityManager.getComponent(projectile, VelocityComponent.class);
        if (projVel != null) {
            float vLen = (float) Math.sqrt(projVel.vx * projVel.vx + projVel.vy * projVel.vy);
            if (vLen > 0) {
                // Combine projectile knockback force and engine default
                float engineBase = configService != null ? configService.getPhysicsConfig().baseKnockbackForce : 0;
                float totalStrength = pc.knockbackForce + engineBase;

                kbX = (projVel.vx / vLen) * totalStrength;
                kbY = (projVel.vy / vLen) * totalStrength;
            }
        }

        // Add DamageRequest only if we should deal damage
        if (shouldDealDamage) {
            entityManager.addComponent(victim, new DamageRequest(pc.ownerId, (int)pc.damage, kbX, kbY));
        }
        
        // Spawn bullet hole decal only on obstacles
        if (entityManager.hasComponent(victim, ObstacleComponent.class)) {
            TransformComponent vt = entityManager.getComponent(victim, TransformComponent.class);
            if (vt != null) {
                entityFactory.createBulletHoleDecal(vt.x, vt.y);
            }
        }
        
        // Projectile takes self-damage to die (unless piercing)
        if (pc.behavior != ProjectileComponent.Behavior.PIERCING) {
            pc.hasImpacted = true;
            pc.damage = 0;
            entityManager.addComponent(projectile, new DamageRequest(victim.getId(), DamageSystem.FATAL_DAMAGE));

            VelocityComponent v = entityManager.getComponent(projectile, VelocityComponent.class);
            if (v != null) {
                v.vx = 0;
                v.vy = 0;
            }
        }
    }

    private void handleAmmoPickup(Entity pickup, Entity player) {
        AmmoPickupComponent ammo = entityManager.getComponent(pickup, AmmoPickupComponent.class);
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        
        if (inv != null && ammo != null && ammo.ammoId != null) {
            inv.addAmmo(ammo.ammoId, ammo.amount);
            entityManager.removeEntity(pickup);
        }
    }

    private void resolvePush(Entity e1, Entity e2, TransformComponent t1, ColliderComponent c1, TransformComponent t2, ColliderComponent c2) {
        boolean e1Static = entityManager.hasComponent(e1, ObstacleComponent.class);
        boolean e2Static = entityManager.hasComponent(e2, ObstacleComponent.class);

        // Do not push if both are dynamic units (player/ai), prevents jittering
        if (!e1Static && !e2Static) return;

        Vector2 diff = new Vector2(t1.x - t2.x, t1.y - t2.y);
        float dist = diff.len();
        if (dist < 0.0001f) diff.set(1, 0); 
        
        float overlap = (c1.radius + c2.radius) - dist;
        
        // Add a small skin width/epsilon to prevent jitter
        if (overlap < 0.1f) return;

        diff.nor().scl(overlap);

        if (e1Static && e2Static) return; 
        if (e1Static) {
            t2.x += diff.x; 
            t2.y += diff.y;
        } else if (e2Static) {
            t1.x -= diff.x;
            t1.y -= diff.y;
        } else {
            t1.x -= diff.x * 0.5f;
            t1.y -= diff.y * 0.5f;
            t2.x += diff.x * 0.5f;
            t2.y += diff.y * 0.5f;
        }
    }
}
