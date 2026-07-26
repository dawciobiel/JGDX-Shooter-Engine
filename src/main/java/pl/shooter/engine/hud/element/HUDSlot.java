package pl.shooter.engine.hud.element;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;

/**
 * One rendered inventory slot, produced by {@link SlotListElement} from an inventory
 * collection. A slot shows either an {@link #texture icon}, a {@link #fallbackColor}
 * box, or a centred {@link #label}, plus an optional {@link #count} and {@link #number}.
 */
public class HUDSlot {
    /** Icon texture, or {@code null} to fall back to colour/label. */
    public Texture texture;
    /** Inner box colour drawn when there is no icon, or {@code null}. */
    public Color fallbackColor;
    /** Short centred text (e.g. ammo id) when there is no icon or colour, or {@code null}. */
    public String label;
    /** Stack or ammo count; values {@code <= 0} are not shown. */
    public int count;
    /** Whether this slot is the active selection. */
    public boolean active;
    /** 1-based slot number (maps to WEAPON_1..9); {@code 0} means none. */
    public int number;
}
