package pl.shooter.engine.events;

import pl.shooter.engine.ecs.Entity;

/**
 * A melee attack was swung. Published once the cooldown has cleared, before knowing whether anything
 * was in range — the swing is what makes the noise, so a miss has to be audible too. Landing a hit is
 * reported separately by {@link HitEvent}.
 */
public class MeleeEvent implements Event {
    public final Entity attacker;

    public MeleeEvent(Entity attacker) {
        this.attacker = attacker;
    }
}
