package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Component representing a burning effect (Damage over Time).
 */
public class BurningComponent implements Component {
    public float damagePerSecond;
    public float duration;
    public float timer;
    public float accumulator;
    public int attackerId;

    public BurningComponent() {}

    public BurningComponent(float damagePerSecond, float duration, int attackerId) {
        this.damagePerSecond = damagePerSecond;
        this.duration = duration;
        this.timer = duration;
        this.attackerId = attackerId;
        this.accumulator = 0;
    }
}
