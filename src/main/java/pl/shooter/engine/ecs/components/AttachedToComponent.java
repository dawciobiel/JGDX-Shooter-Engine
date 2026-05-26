package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Attaches an entity to a parent entity with an offset.
 */
public class AttachedToComponent implements Component {
    public long parentId;
    public float offsetX;
    public float offsetY;

    public AttachedToComponent() {}

    public AttachedToComponent(long parentId, float offsetX, float offsetY) {
        this.parentId = parentId;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
    }
}
