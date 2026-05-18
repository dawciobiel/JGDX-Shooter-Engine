package pl.shooter.engine.events;

import pl.shooter.engine.ecs.Entity;

public class ReloadEvent implements Event {
    public final Entity shooter;

    public ReloadEvent(Entity shooter) {
        this.shooter = shooter;
    }
}
