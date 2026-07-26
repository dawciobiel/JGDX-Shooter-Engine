package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * A consumable item the player carries and activates on demand (via {@code USE_ITEM}).
 *
 * <p>Data-driven: declared on a pickup prefab, e.g.
 * {@code "UsableItem": { "itemId": "medkit", "effect": "HEAL", "magnitude": 25 }}.
 * Picked up into {@link InventoryComponent} as a consumable stack (grouped by
 * {@link #itemId}) instead of being applied instantly, then applied and consumed by
 * {@code UsableItemSystem}. Instant health pickups ({@link HealthPickupComponent})
 * are unaffected and keep applying on pickup.</p>
 */
public class UsableItemComponent implements Component {
    /** Effects a usable item can produce when activated. */
    public enum Effect { HEAL }

    /** Stacking key; items with the same id stack into one inventory slot. */
    public String itemId;
    /** Display name (HUD / logs). */
    public String name;
    /** What happens on use. */
    public Effect effect = Effect.HEAL;
    /** Effect strength (e.g. HP restored for {@link Effect#HEAL}). */
    public float magnitude;
    /** Whether one unit is removed from the stack on use. */
    public boolean consumedOnUse = true;

    /** Optional inventory-slot icon (UI atlas region / texture path); falls back to {@link #color}. */
    public String icon;
    /** Optional inventory-slot fallback colour (hex) when there is no icon. */
    public String color;

    public UsableItemComponent() {}
}
