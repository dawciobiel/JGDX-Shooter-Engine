package pl.shooter.engine.ecs.systems;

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
    private static final float MAX_PHYSICAL_RADIUS = 14f;

    public MovementSystem(EntityManager entityManager, GameMap map) {
        super(entityManager);
        this.map = map;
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

            float dx = v.vx * v.terrainMultiplier * deltaTime;
            float dy = v.vy * v.terrainMultiplier * deltaTime;

            // Special case for Projectiles: they hit walls and die
            if (entityManager.hasComponent(entity, ProjectileComponent.class)) {
                if (!map.isWalkable(t.x + dx, t.y + dy)) {
                    ProjectileComponent pc = entityManager.getComponent(entity, ProjectileComponent.class);
                    if (pc != null && !pc.hasImpacted) {
                        pc.hasImpacted = true;
                        // Add self-damage request to trigger destruction in DamageSystem
                        entityManager.addComponent(entity, new DamageRequest(-1, DamageSystem.FATAL_DAMAGE));
                        v.vx = 0;
                        v.vy = 0;
                    }
                    continue; // Skip position update
                }
            }

            // Apply movement based on velocity already filtered by LocalAvoidanceSystem
            if (v.vx != 0 || v.vy != 0) {
                pl.shooter.engine.logging.EngineLoggers.ENGINE.info("[DEBUG] [MovementSystem] Moving entity {} by {}, {}", entity.getId(), dx, dy);
                t.x += dx;
                t.y += dy;
            }
        }
    }
}
