package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import pl.shooter.engine.ecs.Component;

/**
 * Defines a circular collision body for an entity.
 */
public class ColliderComponent implements Component {
    public float radius;
    public boolean dynamic = true;
    public int category = pl.shooter.engine.ecs.CollisionLayers.EVERYTHING;
    public int mask = pl.shooter.engine.ecs.CollisionLayers.EVERYTHING;

    public ColliderComponent() {} 
    public ColliderComponent(float radius) {
        this.radius = radius;
    }

    @com.fasterxml.jackson.annotation.JsonSetter("category")
    public void setCategory(Object value) {
        if (value instanceof String) {
            this.category = pl.shooter.engine.ecs.CollisionLayers.fromString((String) value);
        } else if (value instanceof Number) {
            this.category = ((Number) value).intValue();
        }
    }

    @com.fasterxml.jackson.annotation.JsonSetter("mask")
    public void setMask(Object value) {
        if (value instanceof String) {
            this.mask = pl.shooter.engine.ecs.CollisionLayers.fromString((String) value);
        } else if (value instanceof Number) {
            this.mask = ((Number) value).intValue();
        } else if (value instanceof java.util.List) {
            int result = 0;
            for (Object item : (java.util.List<?>) value) {
                if (item instanceof String) {
                    result |= pl.shooter.engine.ecs.CollisionLayers.fromString((String) item);
                }
            }
            this.mask = result;
        }
    }
}
