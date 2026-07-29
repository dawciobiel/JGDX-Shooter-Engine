package pl.shooter.engine.events;

import pl.shooter.engine.ecs.Entity;

/**
 * Triggered when an entity picks up an item.
 * <p>
 * Carries the item as well as the picker, so a listener can read what was collected — its own pickup
 * sound, for instance. That means the event has to be published <b>before</b> the item is removed:
 * {@code EntityManager.removeEntity} drops the components synchronously, so afterwards there is nothing
 * left to read. {@code ItemPickupSystem} publishes first for exactly that reason.
 */
public class PickupEvent implements Event {
    /** Who collected it. */
    public final Entity entity;

    /** What was collected. Still alive when this event is delivered, and removed immediately after. */
    public final Entity item;

    public PickupEvent(Entity entity, Entity item) {
        this.entity = entity;
        this.item = item;
    }
}
