package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Component defining projectile behavior.
 */
public class ProjectileComponent implements Component {
    public float damage;
    public boolean piercing;
    public float lifetime;
    public float speed;
    public float knockbackForce = 200.0f;
    public int ownerId;
    public boolean hasImpacted;
    public Behavior behavior = Behavior.STANDARD;

    public enum Behavior {
        STANDARD,
        PIERCING
    }
}
