package pl.shooter.engine.ecs.components.ai;

import pl.shooter.engine.ecs.Component;

/**
 * Ranged half of the AI trait triad — <b>planned, not dead code.</b>
 * <p>
 * Nothing declares this trait and nothing reads it, which is exactly how {@code AttackComponent} and
 * {@code damageMultiplier} looked right before they were deleted. The difference is on record: this
 * is meant for an enemy that shoots the player from a distance, keeping its distance while doing so
 * and fleeing when the player closes in. {@link MovementTraitComponent} is the other half of that
 * one archetype — {@code preferredDistance}, {@code keepDistanceTolerance}, {@code canFlee}.
 * <p>
 * The pattern itself works: the third trait, {@link MeleeTraitComponent}, is read by
 * {@code CombatSystem} and declared by {@code assets/entities/templates/combat/melee_basic.json},
 * which five enemy prefabs use. A shooting enemy would follow the same route — a
 * {@code combat/shooting_basic.json} template beside it, plus a behaviour-tree branch. Keeping
 * distance and fleeing need new behaviour: {@code LocalAvoidanceSystem} avoids obstacles, it does
 * not hold a gap from a target.
 * <p>
 * Do not remove in a dead-code sweep. See {@code docs/tasks.md}.
 */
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
