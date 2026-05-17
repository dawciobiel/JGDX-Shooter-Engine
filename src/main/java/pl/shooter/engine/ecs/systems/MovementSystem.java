package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.world.GameMap;

import java.util.List;

/**
 * Handles entity movement and sliding collisions.
 * Allows entities to overlap with pushable objects to trigger physical interactions.
 */
public class MovementSystem extends GameSystem {
    private final GameMap map;
    private final ConfigService configService;
    private static final float MAX_PHYSICAL_RADIUS = 14f;

    public MovementSystem(EntityManager entityManager, GameMap map, ConfigService configService) {
        super(entityManager);
        this.map = map;
        this.configService = configService;
    }

    @Override
    public void update(float deltaTime) {
        List<Entity> entities = entityManager.getEntitiesWithComponents(
                TransformComponent.class,
                VelocityComponent.class
        );
        
        for (Entity entity : entities) {
            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
            VelocityComponent v = entityManager.getComponent(entity, VelocityComponent.class);

            // Update stun timer and apply knockback damping
            if (v.stunTimer > 0) {
                v.stunTimer -= deltaTime;
                
                // Apply damping from config (default to 0.9 if not available)
                float damping = (configService != null) ? configService.getPhysicsConfig().knockbackDamping : 0.9f;
                v.vx *= damping;
                v.vy *= damping;
                
                // If velocity becomes very small during stun, just zero it out to provide a clean stop
                if (Math.abs(v.vx) < 1f && Math.abs(v.vy) < 1f) {
                    v.vx = 0;
                    v.vy = 0;
                }
            }

            float dx = v.vx * v.terrainMultiplier * deltaTime;
            float dy = v.vy * v.terrainMultiplier * deltaTime;

            // Special case for Projectiles: they hit walls and die
            if (entityManager.hasComponent(entity, ProjectileComponent.class)) {
                // Sub-stepping for projectiles to prevent tunneling through walls
                int steps = 3; 
                float stepDx = dx / steps;
                float stepDy = dy / steps;
                boolean hit = false;
                
                for (int i = 1; i <= steps; i++) {
                    if (!map.isWalkable(t.x + stepDx * i, t.y + stepDy * i)) {
                        ProjectileComponent pc = entityManager.getComponent(entity, ProjectileComponent.class);
                        if (pc != null && !pc.hasImpacted) {
                            pc.hasImpacted = true;
                            entityManager.addComponent(entity, new DamageRequest(-1, DamageSystem.FATAL_DAMAGE));
                            v.vx = 0;
                            v.vy = 0;
                        }
                        hit = true;
                        break;
                    }
                }
                if (hit) continue;
            }

            // Apply movement based on velocity already filtered by LocalAvoidanceSystem
            if (v.vx != 0 || v.vy != 0) {
                t.x += dx;
                t.y += dy;
            }
        }
    }
}
