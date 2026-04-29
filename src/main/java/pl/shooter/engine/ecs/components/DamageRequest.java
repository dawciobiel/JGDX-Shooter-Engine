package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Component added to entities that should receive damage.
 */
public class DamageRequest implements Component {
    public int attackerId;
    public int damage;

    public DamageRequest() {}

    public DamageRequest(int attackerId, int damage) {
        this.attackerId = attackerId;
        this.damage = damage;
    }
}
