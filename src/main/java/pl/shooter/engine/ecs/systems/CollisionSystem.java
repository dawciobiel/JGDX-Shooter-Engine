package pl.shooter.engine.ecs.systems;

import java.util.List;

import com.badlogic.gdx.math.Vector2;

import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.BurningComponent;
import pl.shooter.engine.ecs.components.ColliderComponent;
import pl.shooter.engine.ecs.components.DamageRequest;
import pl.shooter.engine.ecs.components.ObstacleComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.ProjectileComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.TriggerComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.world.GameMap;
import pl.shooter.engine.events.HitNotificationEvent;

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

    private void handleCollision(Entity e1, Entity e2) {
        TransformComponent t1 = entityManager.getComponent(e1, TransformComponent.class);
        ColliderComponent c1 = entityManager.getComponent(e1, ColliderComponent.class);
        TransformComponent t2 = entityManager.getComponent(e2, TransformComponent.class);
        ColliderComponent c2 = entityManager.getComponent(e2, ColliderComponent.class);

        if (t1 == null || c1 == null || t2 == null || c2 == null) return;

        // --- Bitmask Filtering ---
        if ((c1.mask & c2.category) == 0 || (c2.mask & c1.category) == 0) {
            return;
        }

        // --- Ghost AI: Ignore collisions between two AI units ---
        if (entityManager.hasComponent(e1, AIComponent.class) && entityManager.hasComponent(e2, AIComponent.class)) {
            return;
        }

        // --- Ignore Triggers for Projectiles ---
        if ((entityManager.hasComponent(e1, TriggerComponent.class) && entityManager.hasComponent(e2, ProjectileComponent.class)) ||
            (entityManager.hasComponent(e2, TriggerComponent.class) && entityManager.hasComponent(e1, ProjectileComponent.class))) {
            return;
        }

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

            // Standard Physical Collision Resolution (Non-projectiles)
            if (entityManager.isValid(e1) && entityManager.isValid(e2) && 
                !entityManager.hasComponent(e1, ProjectileComponent.class) && 
                !entityManager.hasComponent(e2, ProjectileComponent.class)) {
                resolveOverlap(t1, t2, dist, minDist, e1, e2);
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

        // Handle landmines - trigger detonation on enemy contact
        if (pc.tags.contains("landmine") || pc.tags.contains("trap")) {
            // For now, just apply direct damage to the victim
            DamageRequest landmineDamage = new DamageRequest(pc.ownerId, (int) pc.damage);
            entityManager.addComponent(victim, landmineDamage);
            entityManager.removeEntity(projectile);
            return;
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
                float engineBase = configService != null ? configService.getPhysicsConfig().baseKnockbackForce : 0;
                float totalStrength = pc.knockbackForce + engineBase;

                kbX = (projVel.vx / vLen) * totalStrength;
                kbY = (projVel.vy / vLen) * totalStrength;
            }
        }

        // Add DamageRequest only if we should deal damage
        if (shouldDealDamage) {
            entityManager.addComponent(victim, new DamageRequest(pc.ownerId, (int)pc.damage, kbX, kbY, pc.weaponId));
            
            // Handle status effects
            if ("BURNING".equalsIgnoreCase(pc.statusEffectType)) {
                entityManager.addComponent(victim, new BurningComponent(pc.statusEffectValue, pc.statusEffectDuration, pc.ownerId));
            }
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
        }
    }

    private void resolveOverlap(TransformComponent t1, TransformComponent t2, float dist, float minDist, Entity e1, Entity e2) {
        float overlap = minDist - dist;
        Vector2 diff = new Vector2(t2.x - t1.x, t2.y - t1.y).nor().scl(overlap);

        boolean e1Static = entityManager.hasComponent(e1, ObstacleComponent.class);
        boolean e2Static = entityManager.hasComponent(e2, ObstacleComponent.class);

        if (e1Static && e2Static) return;

        float r1 = getColliderRadius(e1);
        float r2 = getColliderRadius(e2);

        if (e1Static) {
            // Push e2 away from static e1
            if (map == null || map.isAreaWalkable(t2.x + diff.x, t2.y + diff.y, r2)) {
                t2.x += diff.x;
                t2.y += diff.y;
            }
        } else if (e2Static) {
            // Push e1 away from static e2
            if (map == null || map.isAreaWalkable(t1.x - diff.x, t1.y - diff.y, r1)) {
                t1.x -= diff.x;
                t1.y -= diff.y;
            }
        } else {
            // Both are dynamic. Try to push both by 50%
            float pushX = diff.x * 0.5f;
            float pushY = diff.y * 0.5f;

            boolean e1CanMove = (map == null || map.isAreaWalkable(t1.x - pushX, t1.y - pushY, r1));
            boolean e2CanMove = (map == null || map.isAreaWalkable(t2.x + pushX, t2.y + pushY, r2));

            if (e1CanMove && e2CanMove) {
                t1.x -= pushX;
                t1.y -= pushY;
                t2.x += pushX;
                t2.y += pushY;
            } else if (e1CanMove) {
                // e2 is blocked, try to push e1 by 100%
                if (map == null || map.isAreaWalkable(t1.x - diff.x, t1.y - diff.y, r1)) {
                    t1.x -= diff.x;
                    t1.y -= diff.y;
                }
            } else if (e2CanMove) {
                // e1 is blocked, try to push e2 by 100%
                if (map == null || map.isAreaWalkable(t2.x + diff.x, t2.y + diff.y, r2)) {
                    t2.x += diff.x;
                    t2.y += diff.y;
                }
            }
            // If both blocked, do nothing (they stay overlapped)
        }
    }

    private float getColliderRadius(Entity entity) {
        ColliderComponent collider = entityManager.getComponent(entity, ColliderComponent.class);
        return (collider != null) ? collider.radius : 0f;
    }
}
