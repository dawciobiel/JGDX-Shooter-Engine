package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Stores combat-related traits for an entity, like damage modifiers.
 */
public class AttackComponent implements Component {
    public float damageMultiplier = 1.0f;

    public AttackComponent() {}

    public AttackComponent(float damageMultiplier) {
        this.damageMultiplier = damageMultiplier;
    }
}
