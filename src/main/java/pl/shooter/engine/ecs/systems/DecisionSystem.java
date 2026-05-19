package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.math.MathUtils;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.ai.DecisionComponent;

import java.util.List;

import pl.shooter.engine.logging.EngineLoggers;
import org.slf4j.Logger;

/**
 * Utility-based AI Decision System.
 * Calculates scores for configurable actions based on proximity and weights.
 */
public class DecisionSystem extends GameSystem {
    private static final Logger logger = EngineLoggers.ECS;

    public DecisionSystem(EntityManager entityManager) {
        super(entityManager);
    }

    @Override
    public void update(float deltaTime) {
        List<Entity> aiEntities = entityManager.getEntitiesWithComponents(AIComponent.class, TransformComponent.class, DecisionComponent.class);
        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class);

        if (players.isEmpty()) return;
        Entity player = players.getFirst();
        TransformComponent playerPos = entityManager.getComponent(player, TransformComponent.class);

        for (Entity entity : aiEntities) {
            DecisionComponent dc = entityManager.getComponent(entity, DecisionComponent.class);
            TransformComponent enemyPos = entityManager.getComponent(entity, TransformComponent.class);
            
            float distance = (float) Math.sqrt(Math.pow(playerPos.x - enemyPos.x, 2) + Math.pow(playerPos.y - enemyPos.y, 2));

            float bestScore = -1f;
            String bestAction = "IDLE";

            for (DecisionComponent.AIActionConfig config : dc.actions) {
                logger.debug("Entity {} checking trait {}: dist={}, min={}, max={}", 
                    entity.getId(), config.type, distance, config.minRange, config.maxRange);
                
                if (distance >= config.minRange && distance <= config.maxRange) {
                    // Score is constant within the optimal range to ensure AI fires as long as the target is within maxRange
                    float score = config.weight * 100.0f;
                    if (score > bestScore) {
                        bestScore = score;
                        bestAction = config.type;
                    }
                }
            }

            dc.activeActionType = bestAction;
            dc.confidence = bestScore;
            logger.debug("Entity {} decided to: {} (score: {})", entity.getId(), bestAction, bestScore);
        }
    }
}
