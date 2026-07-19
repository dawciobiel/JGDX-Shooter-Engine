package pl.shooter.engine.config.models.hud;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Configuration for progress bar element (e.g., health bar).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class BarElementConfig extends HUDElementConfig {
    @JsonProperty("size")
    public SizeConfig size = new SizeConfig();
    
    @JsonProperty("colors")
    public BarColorsConfig colors = new BarColorsConfig();
    
    @JsonProperty("critical_threshold")
    public float criticalThreshold = 0.3f;
    
    @JsonProperty("direction")
    public String direction = "horizontal"; // "horizontal" or "vertical"
    
    public static class SizeConfig {
        @JsonProperty("width")
        public float width = 150;
        
        @JsonProperty("height")
        public float height = 15;
    }
    
    public static class BarColorsConfig {
        @JsonProperty("background")
        public String background = "#333333";
        
        @JsonProperty("fill")
        public String fill = "#00FF00";
        
        @JsonProperty("critical")
        public String critical = "#FF0000";
    }
}
