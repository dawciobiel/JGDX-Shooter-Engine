package pl.shooter.engine.config.models.hud;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Configuration for group of text elements.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class TextGroupElementConfig extends HUDElementConfig {
    @JsonProperty("elements")
    public List<TextSubElementConfig> elements;
    
    public static class TextSubElementConfig {
        @JsonProperty("text")
        public String text;
        
        @JsonProperty("color")
        public String color = "#FFFFFF";
        
        @JsonProperty("font_size")
        public int fontSize = 18;
        
        @JsonProperty("offset_y")
        public float offsetY = 0;
        
        @JsonProperty("offset_x")
        public float offsetX = 0;
        
        @JsonProperty("shadow")
        public boolean shadow = false;
        
        @JsonProperty("shadow_color")
        public String shadowColor = "#000000";
        
        @JsonProperty("shadow_offset_x")
        public float shadowOffsetX = 1;
        
        @JsonProperty("shadow_offset_y")
        public float shadowOffsetY = 1;
    }
}
