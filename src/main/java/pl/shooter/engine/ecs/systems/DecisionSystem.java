package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.*;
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
        List<Entity> aiEntities = entityManager.getEntitiesWithComponents(AIComponent.class, TransformComponent.class, DecisionComponent.class, InventoryComponent.class);
        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class);

        if (players.isEmpty()) return;
        Entity player = players.getFirst();
        TransformComponent playerPos = entityManager.getComponent(player, TransformComponent.class);

        for (Entity entity : aiEntities) {
            DecisionComponent dc = entityManager.getComponent(entity, DecisionComponent.class);
            InventoryComponent inv = entityManager.getComponent(entity, InventoryComponent.class);
            TransformComponent enemyPos = entityManager.getComponent(entity, TransformComponent.class);

            float distance = Vector2.dst(playerPos.x, playerPos.y, enemyPos.x, enemyPos.y);

            // Reset flags
            dc.wantsToShoot = false;
            dc.wantsToMelee = false;
            dc.wantsToChase = false;
            dc.wantsToFlee = false;

            for (DecisionComponent.AIActionConfig config : dc.actions) {
                if (distance >= config.minRange && distance <= config.maxRange) {
                    if (config.type.equalsIgnoreCase("SHOOT")) {
                        // Check if weapon is ready (ammo and cooldown)
                        for (WeaponComponent weapon : inv.weapons) {
                            if (weapon.magazineAmmo > 0 && (System.nanoTime() / 1_000_000_000.0 - weapon.lastShotTime) >= weapon.fireRate) {
                                dc.wantsToShoot = true;
                                break;
                            }
                        }
                    } else if (config.type.equalsIgnoreCase("MELEE")) {
                        dc.wantsToMelee = true;
                    } else if (config.type.equalsIgnoreCase("CHASE")) {
                        dc.wantsToChase = true;
                    } else if (config.type.equalsIgnoreCase("FLEE")) {
                        dc.wantsToFlee = true;
                    }
                }
            }
        }
    }
}
