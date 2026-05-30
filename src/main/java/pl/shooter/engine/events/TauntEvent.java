package pl.shooter.engine.events;

import pl.shooter.engine.ecs.Entity;

/**
 * Event triggered when an entity performs a taunt.
 */
public class TauntEvent implements Event {
    public final Entity taunter;

    public TauntEvent(Entity taunter) {
        this.taunter = taunter;
    }
}
