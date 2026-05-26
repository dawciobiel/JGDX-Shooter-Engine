package pl.shooter.engine.events;

import pl.shooter.engine.ecs.Entity;

/**
 * Triggered when a bullet/projectile is successfully fired.
 */
public class BulletFiredEvent implements Event {
    public final Entity shooter;
    public final String soundPath;
    public final String muzzleFlashParticle;

    public BulletFiredEvent(Entity shooter, String soundPath, String muzzleFlashParticle) {
        this.shooter = shooter;
        this.soundPath = soundPath;
        this.muzzleFlashParticle = muzzleFlashParticle;
    }
}
