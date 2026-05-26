package pl.shooter.engine.events;

import pl.shooter.engine.ecs.Entity;

public class ManualReloadRequest implements Event {
    public final Entity shooter;

    public ManualReloadRequest(Entity shooter) {
        this.shooter = shooter;
    }
}
