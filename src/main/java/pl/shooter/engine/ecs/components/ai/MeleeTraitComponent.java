package pl.shooter.engine.ecs.components.ai;

import pl.shooter.engine.ecs.Component;

public class MeleeTraitComponent implements Component {
    public float range = 40f;
    public float cooldown = 0.5f;
    public float damage = 10f;
    public float lastAttackTime = 0f;

    public MeleeTraitComponent() {}
}
