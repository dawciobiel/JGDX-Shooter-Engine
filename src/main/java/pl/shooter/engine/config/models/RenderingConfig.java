package pl.shooter.engine.config.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.HashMap;
import java.util.Map;

/**
 * Visual and display settings. Loaded from data/configs/rendering.toml.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RenderingConfig {
    /**
     * Every config file in assets/data/configs/ carries "1.0.0" as a string. This was declared
     * {@code int}, so NightConfig's correct() replaced the file value with the spec default before
     * Jackson ever saw it. Nothing reads this field; the type is fixed so the file and the model
     * agree rather than to make anything work.
     */
    public String version = "1.0.0";

    @JsonProperty("screen")
    private ScreenConfig screen = new ScreenConfig();

    public ScreenConfig getScreen() {
        return screen;
    }

    // Helper accessors for convenience
    public int getWidth() { return screen.width; }
    public int getHeight() { return screen.height; }
    public boolean isFullscreen() { return screen.fullscreen; }
    public AmbientColor getAmbientColor() { return screen.ambientColor; }
    public UIConfig getUi() { return screen.ui; }

    public static class ScreenConfig {
        public int width = 1024;
        public int height = 768;
        public boolean fullscreen = false;

        @JsonProperty("ambientColor")
        public AmbientColor ambientColor = new AmbientColor();
        
        @JsonProperty("ui")
        public UIConfig ui = new UIConfig();
    }

    public static class AmbientColor {
        public float r = 1.0f;
        public float g = 1.0f;
        public float b = 1.0f;
        public float a = 1.0f;
        public float brightness = 1.0f;
    }

    public static class UIConfig {
        public boolean useCustomCursor = true;
        public String cursorImagePath = "assets/ui/crosshairs/image0000.png";
        public String defaultCrosshair = "assets/ui/crosshairs/image0000.png";
        public String defaultWeaponIconPath = "assets/ui/icons/default.png";
        public String dialogueFontPath = "assets/data/fonts/Noto_Sans/static/NotoSans-Regular.ttf";
        
        public float crosshairSize = 32f;
        public float cursorSize = 32f;
        public String crosshairColor = "#FFFFFF";
        public String hudBackgroundColor = "#333333AA";

        public Map<String, String> crosshairMap = new HashMap<>();
    }
}
