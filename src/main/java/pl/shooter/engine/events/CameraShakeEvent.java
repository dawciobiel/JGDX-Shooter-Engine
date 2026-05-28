package pl.shooter.engine.events;

/**
 * Triggered to cause a screenshake effect.
 */
public class CameraShakeEvent implements Event {
    public final float intensity;
    public final float duration;

    public CameraShakeEvent(float intensity, float duration) {
        this.intensity = intensity;
        this.duration = duration;
    }
}
