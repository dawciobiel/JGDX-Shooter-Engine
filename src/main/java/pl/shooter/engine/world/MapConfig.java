package pl.shooter.engine.world;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import pl.shooter.engine.world.tmj.TmjMap;
import java.util.List;
import java.util.Map;

/**
 * Modern Map Configuration aggregate.
 * Separates tilemap data, level settings, and entity placements.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class MapConfig {
    public LevelSettings settings = new LevelSettings();
    public TileLayer tileLayer = new TileLayer();
    public List<EntityEntry> entities;
    public SpawnPoint playerSpawn;
    public TmjMap tmjMap;

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LevelSettings {
        public String mapName = "Unnamed Map";
        public String backgroundTexture;
        public String characterPrefab; // Path to player character prefab
        public AmbientColor ambientColor = new AmbientColor();
        public StartingEquipment startingEquipment = new StartingEquipment();
        public Soundscape soundscape = new Soundscape();
        public MapCompletionConfig completion;
        
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class AmbientColor {
            public float r = 0.1f, g = 0.1f, b = 0.2f, a = 1.0f;
            public float brightness = 1.0f;
        }

        public static class StartingEquipment {
            public List<String> weapons;
            public Map<String, Integer> ammo;
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Soundscape {
            public List<AmbientLoop> loops = new java.util.ArrayList<>();
            public List<RandomAmbientEvent> randomEvents = new java.util.ArrayList<>();

            public static class AmbientLoop {
                public String path;
                public float volume = 0.5f;
            }

            public static class RandomAmbientEvent {
                public String path;
                public float minInterval = 10f;
                public float maxInterval = 30f;
                public float volume = 0.5f;
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TileLayer {
        public String tilesetPath;
        public int tileSize = 32;
        public int displaySize = 32;
        public List<Integer> collidableTiles; // IDs of tiles that have collisions
        public int[][] data;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EntityEntry {
        public String role;       // e.g. PLAYER, ENEMY, SPAWNER
        public String prefabPath; // e.g. "characters/zombie"
        public float x, y;
        public float width, height;
        public java.util.Map<String, Object> properties = new java.util.HashMap<>();
        /**
         * Per-instance component overrides (component alias &rarr; field values), deep-merged on
         * top of the prefab when this entry is spawned. Parsed from the {@code comp.*} properties
         * of the Tiled object — see {@link ComponentOverrideParser}.
         */
        public java.util.Map<String, Object> componentOverrides = new java.util.HashMap<>();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SpawnPoint {
        public float x, y;
    }
}
