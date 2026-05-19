package pl.shooter.engine.ecs.systems;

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
 * Sets multiple active action flags based on proximity and configuration.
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

            // Reset flags
            dc.wantsToShoot = false;
            dc.wantsToMelee = false;
            dc.wantsToChase = false;
            dc.wantsToFlee = false;

            for (DecisionComponent.AIActionConfig config : dc.actions) {
                if (distance >= config.minRange && distance <= config.maxRange) {
                    switch (config.type.toUpperCase()) {
                        case "SHOOT" -> dc.wantsToShoot = true;
                        case "MELEE" -> dc.wantsToMelee = true;
                        case "CHASE" -> dc.wantsToChase = true;
                        case "FLEE"  -> dc.wantsToFlee = true;
                    }
                    logger.debug("Entity {} action activated: {}", entity.getId(), config.type);
                }
            }
        }
    }
}
