package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.DecalComponent;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages the lifecycle of visual decals.
 */
public class DecalSystem extends GameSystem {

    public DecalSystem(EntityManager entityManager) {
        super(entityManager);
    }

    @Override
    public void update(float deltaTime) {
        List<Entity> decals = entityManager.getEntitiesWithComponents(DecalComponent.class);
        List<Entity> toRemove = new ArrayList<>();

        for (Entity entity : decals) {
            DecalComponent d = entityManager.getComponent(entity, DecalComponent.class);
            d.timer += deltaTime;

            if (d.timer >= d.duration) {
                toRemove.add(entity);
            }
        }

        for (Entity entity : toRemove) {
            entityManager.removeEntity(entity);
        }
    }
}
