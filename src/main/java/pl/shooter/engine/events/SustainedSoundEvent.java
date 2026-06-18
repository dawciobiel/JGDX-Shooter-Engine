package pl.shooter.engine.events;

import pl.shooter.engine.ecs.Entity;

/**
 * Event published to start or stop a sustained (looping) sound for a weapon.
 */
public class SustainedSoundEvent implements Event {
    public final Entity entity;
    public final String soundPath;
    public final boolean shouldPlay;

    public SustainedSoundEvent(Entity entity, String soundPath, boolean shouldPlay) {
        this.entity = entity;
        this.soundPath = soundPath;
        this.shouldPlay = shouldPlay;
    }
}
