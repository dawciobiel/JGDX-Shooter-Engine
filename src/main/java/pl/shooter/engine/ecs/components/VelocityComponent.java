package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import pl.shooter.engine.ecs.Component;

/**
 * Stores velocity data and terrain-based speed modifiers.
 */
public class VelocityComponent implements Component {
    @JsonIgnore
    public float vx;
    @JsonIgnore
    public float vy;
    @JsonIgnore
    public float terrainMultiplier = 1.0f;
    @JsonIgnore
    public float stunTimer = 0.0f; // If > 0, external forces (like knockback) override steering
    
    public float baseSpeed = 150f; 

    public VelocityComponent() {}
    public VelocityComponent(float vx, float vy) {
        this.vx = vx;
        this.vy = vy;
    }
}
