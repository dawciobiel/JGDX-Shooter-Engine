package pl.shooter.engine.config.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HashMap;
import java.util.Map;

/**
 * Visual and display settings. Loaded from config/rendering.toml.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RenderingConfig {
    // ... (rest of class)
    public static class UIConfig {
        public boolean useCustomCursor = false;
        public String cursorImagePath = null;
        public String defaultWeaponIconPath = null;
        
        public Map<String, String> crosshairMap = new HashMap<>();
        public String defaultCrosshair = "ui/crosshairs/default";
    }
}
