package pl.shooter.engine.config.models.hud;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Configuration for single text element.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class TextElementConfig extends HUDElementConfig {
    @JsonProperty("text")
    public String text;
    
    @JsonProperty("font_size")
    public int fontSize = 18;
    
    @JsonProperty("color")
    public String color = "#FFFFFF";
    
    @JsonProperty("shadow")
    public boolean shadow = false;
    
    @JsonProperty("shadow_color")
    public String shadowColor = "#000000";
    
    @JsonProperty("shadow_offset_x")
    public float shadowOffsetX = 1;
    
    @JsonProperty("shadow_offset_y")
    public float shadowOffsetY = 1;
}
