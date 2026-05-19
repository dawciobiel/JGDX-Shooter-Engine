package pl.shooter.engine.ecs.components.ai;

import pl.shooter.engine.ecs.Component;

public class ShootingTraitComponent implements Component {
    public float minRange = 0f;
    public float maxRange = 500f;
    public float cooldown = 1.0f;
    public float lastShotTime = 0f;
    public String projectilePrefab = "entities/prefabs/PROJECTILE_bullet/config.json";

    public ShootingTraitComponent() {}
}
