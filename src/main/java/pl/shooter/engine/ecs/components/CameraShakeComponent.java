package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Adds a screenshake effect to the entity (usually player).
 */
public class CameraShakeComponent implements Component {
    public float intensity;
    public float duration;
    public float timer;

    public CameraShakeComponent() {}

    public CameraShakeComponent(float intensity, float duration) {
        this.intensity = intensity;
        this.duration = duration;
        this.timer = duration;
    }
}
