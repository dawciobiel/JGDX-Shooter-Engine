package pl.shooter.engine.events;

import pl.shooter.engine.ecs.Entity;

public class IdleSoundEvent implements Event {
    public final Entity entity;
    public final boolean shouldPlay;

    public IdleSoundEvent(Entity entity, boolean shouldPlay) {
        this.entity = entity;
        this.shouldPlay = shouldPlay;
    }
}
