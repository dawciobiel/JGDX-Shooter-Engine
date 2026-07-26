package pl.shooter.engine.events;

import java.util.List;

/**
 * Toggles the controls-help overlay. When {@link #rows} is non-null the overlay is shown as a
 * two-column table (keys | action); {@code null} hides it. Use {@link #hide()} to hide.
 */
public class HelpEvent implements Event {
    /** Heading shown above the table, or {@code null}. */
    public final String title;
    /** Table rows, each {@code {keys, action}}; {@code null} hides the overlay. */
    public final List<String[]> rows;
    /** Footer line shown below the table, or {@code null}. */
    public final String footer;

    public HelpEvent(String title, List<String[]> rows, String footer) {
        this.title = title;
        this.rows = rows;
        this.footer = footer;
    }

    /** Event that hides the overlay. */
    public static HelpEvent hide() {
        return new HelpEvent(null, null, null);
    }
}
