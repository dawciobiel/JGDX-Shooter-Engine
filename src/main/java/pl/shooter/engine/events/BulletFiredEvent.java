package pl.shooter.engine.events;

import pl.shooter.engine.ecs.Entity;

/**
 * Triggered when a bullet/projectile is successfully fired.
 * <p>
 * Published <b>once</b> per shot, from the fire path that knows what was fired. It used to be
 * published twice — once by the update loop and again by {@code fireProjectile}, both reachable from
 * one trigger pull through a synchronous event bus — so every gunshot in the game played its recording
 * twice within the same frame. That is not a louder shot but a shot plus its own echo a millisecond
 * later, which is why raising the volume never sounded right.
 */
public class BulletFiredEvent implements Event {
    public final Entity shooter;
    public final String soundPath;
    public final String muzzleFlashParticle;

    /**
     * The projectile that was just created, or {@code null} for a weapon that fires none — a raycast or
     * a lightning arc.
     * <p>
     * Carrying the entity rather than a path is what lets the shot use the full sound declaration on the
     * projectile prefab: variants, pitch variation, a concurrency budget. A resolved {@code String}
     * would have flattened all of that back into one fixed file.
     */
    public final Entity projectile;

    public BulletFiredEvent(Entity shooter, String soundPath, String muzzleFlashParticle) {
        this(shooter, soundPath, muzzleFlashParticle, null);
    }

    public BulletFiredEvent(Entity shooter, String soundPath, String muzzleFlashParticle, Entity projectile) {
        this.shooter = shooter;
        this.soundPath = soundPath;
        this.muzzleFlashParticle = muzzleFlashParticle;
        this.projectile = projectile;
    }
}
