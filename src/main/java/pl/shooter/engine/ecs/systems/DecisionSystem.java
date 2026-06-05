package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.ecs.components.ai.DecisionComponent;
import pl.shooter.engine.world.GameMap;

import java.util.List;

/**
 * Utility-based AI Decision System.
 * Sets multiple active action flags based on proximity and configuration.
 * Includes "cleanShotOnly" logic to prevent friendly fire and obstacle hits.
 */
public class DecisionSystem extends GameSystem {

    private final ConfigService configService;
    private GameMap map;

    public DecisionSystem(EntityManager entityManager, ConfigService configService) {
        super(entityManager);
        this.configService = configService;
    }

    public void setMap(GameMap map) {
        this.map = map;
    }

    @Override
    public void update(float deltaTime) {
        List<Entity> aiEntities = entityManager.getEntitiesWithComponents(AIComponent.class, TransformComponent.class, DecisionComponent.class);
        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class);

        if (players.isEmpty()) return;
        Entity player = players.getFirst();
        TransformComponent playerPos = entityManager.getComponent(player, TransformComponent.class);

        boolean globalCleanShotOnly = configService != null && configService.getGameplayConfig().cleanShotOnly;

        for (Entity entity : aiEntities) {
            DecisionComponent dc = entityManager.getComponent(entity, DecisionComponent.class);
            IntentComponent ic = entityManager.getComponent(entity, IntentComponent.class);
            if (ic == null) {
                ic = new IntentComponent();
                entityManager.addComponent(entity, ic);
            }
            TransformComponent enemyPos = entityManager.getComponent(entity, TransformComponent.class);

            float distance = Vector2.dst(playerPos.x, playerPos.y, enemyPos.x, enemyPos.y);

            // Reset flags
            ic.wantsToShoot = false;
            ic.wantsToMelee = false;

            for (DecisionComponent.AIActionConfig config : dc.actions) {
                if (distance >= config.minRange && distance <= config.maxRange) {
                    if (config.type.equalsIgnoreCase("SHOOT")) {
                        boolean canShoot = true;
                        
                        if (globalCleanShotOnly) {
                            canShoot = isLineOfFireClear(enemyPos.x, enemyPos.y, playerPos.x, playerPos.y, entity);
                        }

                        if (canShoot) {
                            ic.wantsToShoot = true;
                            ic.targetX = playerPos.x;
                            ic.targetY = playerPos.y;
                        }
                    } else if (config.type.equalsIgnoreCase("MELEE")) {
                        ic.wantsToMelee = true;
                    }
                }
            }
        }
    }

    private boolean isLineOfFireClear(float x1, float y1, float x2, float y2, Entity shooter) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);

        // Simple raycast check
        int steps = (int)(dist / 16f); // Check every 16 units
        if (steps < 2) return true;

        for (int i = 1; i < steps; i++) {
            float tx = x1 + (dx * i / steps);
            float ty = y1 + (dy * i / steps);

            // 1. Check Map (Walls)
            if (map != null && !map.isWalkable(tx, ty)) {
                return false;
            }

            // 2. Check Entities (Allies)
            for (Entity entity : entityManager.getEntitiesWithComponents(TransformComponent.class, ColliderComponent.class)) {
                if (entity.equals(shooter)) continue;
                
                // If it is the player, we don't block the shot (that is our target!)
                if (entityManager.hasComponent(entity, PlayerComponent.class)) continue;

                // Pickups and items shouldn't block shots in logic
                if (entityManager.hasComponent(entity, AmmoPickupComponent.class) || 
                    entityManager.hasComponent(entity, HealthPickupComponent.class)) continue;

                TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
                ColliderComponent c = entityManager.getComponent(entity, ColliderComponent.class);
                
                if (Vector2.dst(tx, ty, t.x, t.y) < c.radius) {
                    // Hit something else (ally or solid object) before the player
                    return false;
                }
            }
        }
        return true;
    }
}
