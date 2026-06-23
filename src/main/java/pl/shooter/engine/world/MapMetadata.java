package pl.shooter.engine.world;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Map;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class MapMetadata {
    public String version = "2.0.0";
    public String mapId;
    public String displayName;
    public String description;
    
    public RenderSettings render = new RenderSettings();
    public AudioSettings audio = new AudioSettings();
    public GameplaySettings gameplay = new GameplaySettings();
    public MapCompletionConfig completion;

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RenderSettings {
        public AmbientColor ambientColor = new AmbientColor();
        public boolean lightingEnabled = true;
        public boolean shadowsEnabled = false;
        
        public static class AmbientColor {
            public float r = 1f, g = 1f, b = 1f, a = 1f;
            public float brightness = 1f;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AudioSettings {
        public String backgroundMusic;
        public List<String> ambientSounds;
        public Soundscape soundscape = new Soundscape();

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
    public static class GameplaySettings {
        public int maxPlayers;
        public String characterPrefab;
        public StartingEquipment startingEquipment = new StartingEquipment();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StartingEquipment {
        public List<String> weapons;
        public Map<String, Integer> ammo;
    }
}
