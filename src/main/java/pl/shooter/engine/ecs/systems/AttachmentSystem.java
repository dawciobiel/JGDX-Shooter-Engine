package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.AttachedToComponent;
import pl.shooter.engine.ecs.components.TransformComponent;

import java.util.List;

/**
 * Updates the position of attached entities relative to their parents.
 */
public class AttachmentSystem extends GameSystem {

    public AttachmentSystem(EntityManager entityManager) {
        super(entityManager);
    }

    @Override
    public void update(float deltaTime) {
        List<Entity> attachedEntities = entityManager.getEntitiesWithComponents(
                AttachedToComponent.class, 
                TransformComponent.class
        );

        for (Entity entity : attachedEntities) {
            AttachedToComponent atc = entityManager.getComponent(entity, AttachedToComponent.class);
            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);

            Entity parent = entityManager.getEntityById((int)atc.parentId);
            if (parent != null) {
                TransformComponent parentT = entityManager.getComponent(parent, TransformComponent.class);
                if (parentT != null) {
                    // Simple offset: rotation relative to shooter would require vector math
                    // Keeping it simple for now: ParentPos + Offset
                    t.x = parentT.x + atc.offsetX;
                    t.y = parentT.y + atc.offsetY;
                    t.rotation = parentT.rotation; // Inherit rotation if needed
                }
            } else {
                // Parent gone, clean up child
                entityManager.removeEntity(entity);
            }
        }
    }
}
