package pl.shooter.engine.config.models.hud;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Configuration for panel element (container with background and child elements).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class PanelElementConfig extends HUDElementConfig {
    @JsonProperty("size")
    public SizeConfig size = new SizeConfig();
    
    @JsonProperty("background_color")
    public String backgroundColor = "#333333AA";
    
    @JsonProperty("elements")
    public List<HUDElementConfig> elements;
    
    public static class SizeConfig {
        @JsonProperty("width")
        public float width = 210;
        
        @JsonProperty("height")
        public float height = 70;
    }
}
