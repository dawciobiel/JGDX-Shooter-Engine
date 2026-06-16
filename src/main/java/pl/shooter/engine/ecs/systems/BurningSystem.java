package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.BurningComponent;
import pl.shooter.engine.ecs.components.DamageRequest;
import pl.shooter.engine.ecs.components.HealthComponent;

import java.util.ArrayList;
import java.util.List;

/**
 * System that processes BurningComponent and applies periodic damage.
 */
public class BurningSystem extends GameSystem {

    public BurningSystem(EntityManager entityManager) {
        super(entityManager);
    }

    @Override
    public void update(float deltaTime) {
        List<Entity> burningEntities = entityManager.getEntitiesWithComponents(BurningComponent.class, HealthComponent.class);
        List<Entity> toRemove = new ArrayList<>();

        for (Entity entity : burningEntities) {
            BurningComponent bc = entityManager.getComponent(entity, BurningComponent.class);
            HealthComponent hc = entityManager.getComponent(entity, HealthComponent.class);

            if (hc.isDead) {
                toRemove.add(entity);
                continue;
            }

            // Update timer
            bc.timer -= deltaTime;
            
            // Accumulate damage
            bc.accumulator += bc.damagePerSecond * deltaTime;
            
            if (bc.accumulator >= 1.0f) {
                int damageToApply = (int) bc.accumulator;
                entityManager.addComponent(entity, new DamageRequest(bc.attackerId, damageToApply));
                bc.accumulator -= damageToApply;
            }

            if (bc.timer <= 0) {
                toRemove.add(entity);
            }
        }

        for (Entity entity : toRemove) {
            entityManager.removeComponent(entity, BurningComponent.class);
        }
    }
}
