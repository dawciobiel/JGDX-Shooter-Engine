package pl.shooter.engine.config.models;

import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Core engine settings. Loaded from data/configs/engine.toml.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class EngineConfig {
    @JsonProperty("paths")
    public PathsConfig paths = new PathsConfig();
    
    @JsonProperty("entityRoles")
    public Map<String, String> entityRoles = new HashMap<>();
    
    @JsonProperty("debug")
    public DebugConfig debug = new DebugConfig();
    
    @JsonProperty("performance")
    public PerformanceConfig performance = new PerformanceConfig();

    @JsonProperty("combat")
    public CombatConfig combat = new CombatConfig();

    @JsonProperty("rendererMode")
    public String rendererMode = "PROCEDURAL";

    public static class PathsConfig {
        @JsonProperty("assetsRoot")
        public String assetsRoot = "assets";
        
        @JsonProperty("entities")
        public String entities = "entities";
        
        @JsonProperty("world")
        public String world = "world";
        
        @JsonProperty("ui")
        public String ui = "ui";
        
        @JsonProperty("audio")
        public String audio = "audio";
        
        @JsonProperty("shaders")
        public String shaders = "shaders";
        
        @JsonProperty("fonts")
        public String fonts = "fonts";
        
        @JsonProperty("configs")
        public String configs = "data/configs";

        public String getPath(String path) {
            return assetsRoot + "/" + path;
        }
    }

    public static class DebugConfig {
        @JsonProperty("showHitboxes")
        public boolean showHitboxes = true;
        
        @JsonProperty("showFps")
        public boolean showFps = true;
        
        @JsonProperty("showPaths")
        public boolean showPaths = true;

        @JsonProperty("showEnemySight")
        public boolean showEnemySight = false;

        @JsonProperty("showProfiler")
        public boolean showProfiler = false;
        
        /**
         * Writes the player's stats to the log on every death event involving them — their own and
         * each of their kills. Not an on-screen overlay, unlike every {@code show*} key here; the
         * output is a pair of DEBUG lines from {@code PlayerStatsSystem.logDebugStats}.
         */
        @JsonProperty("logPlayerStats")
        public boolean logPlayerStats = false;
        
        @JsonProperty("startMap")
        public String startMap = null;
        
        @JsonProperty("forceRendererMode")
        public String forceRendererMode = null; // null = follow entity config
        
        @JsonProperty("invinciblePlayer")
        public boolean invinciblePlayer = false;
        
        @JsonProperty("infiniteAmmo")
        public boolean infiniteAmmo = false;
    }
    
    public static class PerformanceConfig {
        @JsonProperty("targetFps")
        public int targetFps = 60;
        
        @JsonProperty("maxGlobalEntities")
        public int maxGlobalEntities = 100;
    }

    public static class CombatConfig {
        @JsonProperty("minEmptyClickDelay")
        public float minEmptyClickDelay = 0.250f;
    }
}
