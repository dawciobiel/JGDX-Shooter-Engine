package pl.shooter.engine.ecs.components.ai;

import pl.shooter.engine.ecs.Component;

public class MovementTraitComponent implements Component {
    public float preferredDistance = 100f;
    public float keepDistanceTolerance = 20f;
    public boolean canFlee = true;

    public MovementTraitComponent() {}
}
