package pl.shooter.engine.config.models.hud;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Main configuration for HUD layout.
 * Loaded from hud-layout.json files.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class HUDLayoutConfig {
    @JsonProperty("version")
    public String version = "1.0.0";
    
    @JsonProperty("layout")
    public LayoutConfig layout = new LayoutConfig();

    /** Screen dim drawn behind persistent center messages (end-of-map summary, game over). */
    @JsonProperty("messageBackdrop")
    public MessageBackdropConfig messageBackdrop = new MessageBackdropConfig();

    public static class LayoutConfig {
        @JsonProperty("elements")
        public List<HUDElementConfig> elements;
    }

    public static class MessageBackdropConfig {
        @JsonProperty("enabled")
        public boolean enabled = true;

        @JsonProperty("color")
        public String color = "#000000";

        /** Alpha [0..1] of the dim. */
        @JsonProperty("opacity")
        public float opacity = 0.6f;
    }
}
