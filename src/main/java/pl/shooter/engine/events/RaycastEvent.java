package pl.shooter.engine.events;

import pl.shooter.engine.ecs.Entity;

/**
 * Event published when a raycast weapon is fired.
 */
public class RaycastEvent implements Event {
    public enum Type { LASER, LIGHTNING }

    public final float startX, startY, endX, endY;
    public final String soundPath;
    public final String laserColor;
    public final float beamWidth;
    public final Type type;

    public RaycastEvent(float startX, float startY, float endX, float endY, String soundPath, String laserColor, float beamWidth) {
        this(startX, startY, endX, endY, soundPath, laserColor, beamWidth, Type.LASER);
    }

    public RaycastEvent(float startX, float startY, float endX, float endY, String soundPath, String laserColor, float beamWidth, Type type) {
        this.startX = startX;
        this.startY = startY;
        this.endX = endX;
        this.endY = endY;
        this.soundPath = soundPath;
        this.laserColor = laserColor;
        this.beamWidth = beamWidth;
        this.type = type;
    }
}
