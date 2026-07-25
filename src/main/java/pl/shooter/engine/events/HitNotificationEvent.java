package pl.shooter.engine.events;

import pl.shooter.engine.ecs.Entity;

/**
 * Event fired when a target is hit, used for hit notifications and counters.
 */
public class HitNotificationEvent implements Event {
    public final Entity attacker;
    public final Entity victim;

    public HitNotificationEvent(Entity attacker, Entity victim) {
        this.attacker = attacker;
        this.victim = victim;
    }
}
