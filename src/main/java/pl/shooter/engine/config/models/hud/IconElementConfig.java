package pl.shooter.engine.config.models.hud;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Configuration for icon element (texture image).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class IconElementConfig extends HUDElementConfig {
    @JsonProperty("size")
    public float size = 58;
    
    @JsonProperty("default_icon")
    public String defaultIcon;
    
    @JsonProperty("tint")
    public String tint = "#FFFFFF";
    
    @JsonProperty("preserve_aspect_ratio")
    public boolean preserveAspectRatio = true;
}
