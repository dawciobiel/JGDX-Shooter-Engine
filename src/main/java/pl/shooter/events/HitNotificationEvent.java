package pl.shooter.events;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.events.Event;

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
