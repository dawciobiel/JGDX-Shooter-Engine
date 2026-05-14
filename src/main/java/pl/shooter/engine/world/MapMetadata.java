package pl.shooter.engine.world;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Map;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class MapMetadata {
    public int version;
    public String mapId;
    public String displayName;
    public String description;
    
    public RenderSettings render = new RenderSettings();
    public AudioSettings audio = new AudioSettings();
    public GameplaySettings gameplay = new GameplaySettings();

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
