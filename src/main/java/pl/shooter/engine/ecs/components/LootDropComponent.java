package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Optional per-unit loot-drop override. When a unit carrying this component dies to the
 * player, its death spawns {@link #prefab} with probability {@link #chance}, instead of the
 * default behaviour (dropping ammo matching the weapon the player killed with).
 *
 * <p>Data-driven: declared in a prefab as
 * {@code "LootDrop": { "prefab": "assets/entities/prefabs/PICKUP_9mm_std/config.json", "chance": 0.5 }}.</p>
 */
public class LootDropComponent implements Component {
    /** Pickup prefab path to spawn on death. */
    public String prefab;

    /** Drop probability in [0, 1]. */
    public float chance = 1.0f;

    public LootDropComponent() {}
}
