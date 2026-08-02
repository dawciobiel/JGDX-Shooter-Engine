package pl.shooter.engine.ecs.components.ai;

import pl.shooter.engine.ecs.Component;

/**
 * Positioning half of the AI trait triad — <b>planned, not dead code.</b>
 * <p>
 * Belongs to the same intended archetype as {@link ShootingTraitComponent}: an enemy that shoots from
 * a distance, holds that distance, and flees when the player closes in. These three fields are the
 * holding-and-fleeing part of it. Nothing declares or reads the trait yet.
 * <p>
 * Do not remove in a dead-code sweep. See {@link ShootingTraitComponent} and {@code docs/tasks.md}.
 */
public class MovementTraitComponent implements Component {
    public float preferredDistance = 100f;
    public float keepDistanceTolerance = 20f;
    public boolean canFlee = true;

    public MovementTraitComponent() {}
}
