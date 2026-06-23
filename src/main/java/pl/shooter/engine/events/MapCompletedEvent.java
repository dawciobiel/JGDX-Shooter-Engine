package pl.shooter.engine.events;

/**
 * Published when all map completion conditions are satisfied and the player
 * has entered the exit zone. Listeners (e.g. PlayState) should trigger the
 * transition to {@link #nextMap}.
 */
public class MapCompletedEvent implements Event {
    /** Map path to load next, or null if this is the final map. */
    public final String nextMap;

    public MapCompletedEvent(String nextMap) {
        this.nextMap = nextMap;
    }
}
