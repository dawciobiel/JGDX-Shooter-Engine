package pl.shooter.engine.events;

import pl.shooter.engine.ecs.Entity;

/**
 * Event published when a raycast weapon is fired.
 */
public class RaycastEvent implements Event {
    public final float startX, startY, endX, endY;
    public final String soundPath;
    public final String laserColor;

    public RaycastEvent(float startX, float startY, float endX, float endY, String soundPath, String laserColor) {
        this.startX = startX;
        this.startY = startY;
        this.endX = endX;
        this.endY = endY;
        this.soundPath = soundPath;
        this.laserColor = laserColor;
    }
}
