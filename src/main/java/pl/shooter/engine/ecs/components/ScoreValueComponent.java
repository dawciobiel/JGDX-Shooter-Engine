package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Points awarded to the player for killing the unit carrying this component.
 *
 * <p>Per-type base score (layer 1 of the scoring hierarchy). When a unit has no
 * {@code ScoreValue}, {@code DamageSystem} falls back to
 * {@code GameplayConfig.defaultKillScore}. Data-driven: declared in a prefab as
 * {@code "ScoreValue": { "value": 300 }}.</p>
 */
public class ScoreValueComponent implements Component {
    /** Points granted on death. */
    public int value = 100;

    public ScoreValueComponent() {}
}
