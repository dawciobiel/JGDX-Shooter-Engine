package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import pl.shooter.engine.ecs.Component;

/**
 * Defines an area that triggers specific actions when entered or exited.
 */
public class TriggerComponent implements Component {
    public enum TriggerType {
        AMBIENT_PLAY,
        AMBIENT_STOP,
        MUSIC_PLAY,
        MUSIC_STOP,
        TRAP,
        MESSAGE,
        ZONE_ENTER,
        EXIT_ZONE
    }

    public TriggerType type;
    public String value;       // e.g., "tunnel_dark_ambient.ogg" or "trap_01"
    public boolean oneShot = false;
    @JsonIgnore
    public boolean activated = false;
    @JsonIgnore
    public boolean isPlayerInside = false;
    
    // Optional parameters for sound triggers
    public boolean isLooping = true;
    public float volume = 0.7f;

    // Default constructor for JSON deserialization
    public TriggerComponent() {}

    public TriggerComponent(TriggerType type, String value) {
        this.type = type;
        this.value = value;
    }
}
