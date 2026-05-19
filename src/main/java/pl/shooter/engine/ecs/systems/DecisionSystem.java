package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.ecs.components.ai.DecisionComponent;

import java.util.List;

/**
 * Utility-based AI Decision System.
 * Sets multiple active action flags based on proximity and configuration.
 */
public class DecisionSystem extends GameSystem {

    public DecisionSystem(EntityManager entityManager) {
        super(entityManager);
    }

    @Override
    public void update(float deltaTime) {
        List<Entity> aiEntities = entityManager.getEntitiesWithComponents(AIComponent.class, TransformComponent.class, DecisionComponent.class, InventoryComponent.class);
        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class);

        if (players.isEmpty()) return;
        Entity player = players.getFirst();
        TransformComponent playerPos = entityManager.getComponent(player, TransformComponent.class);

        for (Entity entity : aiEntities) {
            DecisionComponent dc = entityManager.getComponent(entity, DecisionComponent.class);
            IntentComponent ic = entityManager.getComponent(entity, IntentComponent.class);
            if (ic == null) {
                ic = new IntentComponent();
                entityManager.addComponent(entity, ic);
            }
            InventoryComponent inv = entityManager.getComponent(entity, InventoryComponent.class);
            TransformComponent enemyPos = entityManager.getComponent(entity, TransformComponent.class);

            float distance = Vector2.dst(playerPos.x, playerPos.y, enemyPos.x, enemyPos.y);

            // Reset flags
            ic.wantsToShoot = false;
            ic.wantsToMelee = false;

            for (DecisionComponent.AIActionConfig config : dc.actions) {
                if (distance >= config.minRange && distance <= config.maxRange) {
                    if (config.type.equalsIgnoreCase("SHOOT")) {
                        for (WeaponComponent weapon : inv.weapons) {
                            if (weapon.magazineAmmo > 0) {
                                ic.wantsToShoot = true;
                                ic.targetX = playerPos.x;
                                ic.targetY = playerPos.y;
                                break;
                            }
                        }
                    } else if (config.type.equalsIgnoreCase("MELEE")) {
                        ic.wantsToMelee = true;
                    }
                }
            }
        }
    }
}
