package pl.shooter.engine.ecs.components.ai;

import pl.shooter.engine.ecs.Component;

public class ShootingTraitComponent implements Component {
    public float minRange = 0f;
    public float maxRange = 500f;
    public float cooldown = 1.0f;
    public float lastShotTime = 0f;
    /**
     * Fallback projectile for an AI unit that does not name one.
     * <p>
     * Was {@code entities/prefabs/PROJECTILE_bullet/config.json} — a prefab that does not exist; the
     * one in the repository is {@code PROJECTILE_bullet_std}. Harmless so far only because no prefab
     * declares a {@code ShootingTrait} at all, so this default is unreachable from data.
     */
    public String projectilePrefab = "assets/entities/prefabs/PROJECTILE_bullet_std/config.json";

    public ShootingTraitComponent() {}
}
