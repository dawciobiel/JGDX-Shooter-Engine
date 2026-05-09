package pl.shooter.engine.config.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HashMap;
import java.util.Map;

/**
 * Core engine settings. Loaded from config/engine.toml.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class EngineConfig {
    public PathsConfig paths = new PathsConfig();
    public Map<String, String> entityRoles = new HashMap<>();
    public DebugConfig debug = new DebugConfig();
    public PerformanceConfig performance = new PerformanceConfig();

    public static class PathsConfig {
        public String assetsRoot = "assets";
        public String entities = "entities";
        public String world = "world";
        public String ui = "ui";
        public String audio = "audio";
        public String shaders = "shaders";
        public String fonts = "fonts";
        public String configs = "data/configs";
    }

    public static class DebugConfig {
        public boolean showHitboxes = true;
        public boolean showFps = true;
        public boolean showPaths = true;
        public boolean showProfiler = false;
        public String startMap = null;
        public String forceRendererMode = null; // null = follow entity config
        public boolean invinciblePlayer = false;
        public boolean infiniteAmmo = false;
    }
    
    public static class PerformanceConfig {
        public int targetFps = 60;
        public int maxGlobalEntities = 100;
    }
}
