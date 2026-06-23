package pl.shooter.engine.world;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

/**
 * Declares the conditions required to complete a map and proceed to the next one.
 * The player must always pass through the designated exit zone after conditions are met.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class MapCompletionConfig {

    public enum ConditionType {
        /** All AI enemies on the map must be dead (no alive entities with AIComponent + HealthComponent). */
        KILL_ALL_ENEMIES,
        /** The player must enter a specific trigger zone (identified by zoneId). */
        REACH_ZONE,
        /** The player must collect specific items (future extension). */
        COLLECT_ITEMS
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Condition {
        public ConditionType type;
        /** Zone identifier (for REACH_ZONE condition). Matches TriggerComponent.value of ZONE_ENTER triggers. */
        public String zoneId;
        /** Item identifiers (for COLLECT_ITEMS — future). */
        public List<String> items;
        /** Required item count (for COLLECT_ITEMS — future). */
        public int count = 1;

        public Condition() {}

        public Condition(ConditionType type) {
            this.type = type;
        }
    }

    /** List of conditions to evaluate. */
    public List<Condition> conditions = new ArrayList<>();

    /**
     * If true, ALL conditions must be satisfied (AND).
     * If false (default), ANY single condition suffices (OR).
     */
    @JsonProperty("requireAll")
    public boolean requireAll = false;

    /** Map path to load after completion (e.g. "level_02"). Null means no next map (victory screen). */
    public String nextMap;

    /**
     * The trigger zone ID (TriggerComponent.value for EXIT_ZONE triggers) that the player
     * must enter after conditions are met to complete the map.
     */
    public String exitZoneId;

    public MapCompletionConfig() {}
}
