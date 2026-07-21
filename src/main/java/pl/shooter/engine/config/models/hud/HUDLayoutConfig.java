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
    
    public static class LayoutConfig {
        @JsonProperty("elements")
        public List<HUDElementConfig> elements;
    }
}
