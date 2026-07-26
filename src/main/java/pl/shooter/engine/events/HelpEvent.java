package pl.shooter.engine.events;

/**
 * Toggles the controls-help overlay. A non-null {@link #text} shows the overlay with that
 * content; {@code null} hides it.
 */
public class HelpEvent implements Event {
    /** Pre-built help text to display, or {@code null} to hide the overlay. */
    public final String text;

    public HelpEvent(String text) {
        this.text = text;
    }
}
