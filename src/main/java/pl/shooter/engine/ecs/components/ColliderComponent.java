package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import pl.shooter.engine.ecs.Component;

/**
 * Defines a circular collision body for an entity.
 */
public class ColliderComponent implements Component {
    public float radius;

    public ColliderComponent() {} 
    public ColliderComponent(float radius) {
        this.radius = radius;
    }
}
