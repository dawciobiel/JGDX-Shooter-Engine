package pl.shooter.engine.config.models.hud;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Configuration for a {@code slot_list} element: a row (or column) of inventory slots
 * bound to a collection data source ({@code player.weapons}, {@code player.items},
 * {@code player.ammo}). Each entry is rendered as a slot with an optional icon, index
 * number, stack/ammo count, and an active-slot highlight.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SlotListElementConfig extends HUDElementConfig {
    /** Layout axis: {@code horizontal} (row) or {@code vertical} (column). */
    @JsonProperty("direction")
    public String direction = "horizontal";

    /** Slot edge length in HUD units (scaled by viewport). */
    @JsonProperty("slot_size")
    public float slotSize = 48;

    /** Gap between slots in HUD units. */
    @JsonProperty("spacing")
    public float spacing = 6;

    /** Maximum slots to render; {@code 0} means unbounded. */
    @JsonProperty("max_slots")
    public int maxSlots = 0;

    /** Frame colour drawn around the active slot. */
    @JsonProperty("active_highlight_color")
    public String activeHighlightColor = "#FFCC00";

    /** Slot background colour (supports #RRGGBBAA). */
    @JsonProperty("background_color")
    public String backgroundColor = "#000000AA";

    /** Show the stack/ammo count in the corner of each slot. */
    @JsonProperty("show_count")
    public boolean showCount = true;

    /** Show the 1-based slot number (maps to WEAPON_1..9 for weapons). */
    @JsonProperty("show_index")
    public boolean showIndex = false;

    /** Fallback icon for slots whose entry has none. */
    @JsonProperty("default_icon")
    public String defaultIcon;

    /** Tint applied to slot icons. */
    @JsonProperty("icon_tint")
    public String iconTint = "#FFFFFF";
}
