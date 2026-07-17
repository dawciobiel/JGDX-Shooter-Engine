package pl.shooter.engine.events;

/**
 * Triggered when a remote explosive charge is detonated.
 * Used for sound effects, visual effects, and damage handling.
 */
public class DetonationEvent implements Event {
    public final float x;
    public final float y;
    public final float damage;
    public final int ownerId;

    public DetonationEvent(float x, float y, float damage, int ownerId) {
        this.x = x;
        this.y = y;
        this.damage = damage;
        this.ownerId = ownerId;
    }
}
