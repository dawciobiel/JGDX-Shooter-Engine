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
        public DayNight dayNight = new DayNight();
        public Weather weather = new Weather();

        public static class AmbientColor {
            public float r = 1f, g = 1f, b = 1f, a = 1f;
            public float brightness = 1f;
        }

        /**
         * Day/night cycle for this map. Disabled by default, so a map that says nothing keeps
         * the static {@link #ambientColor}.
         */
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class DayNight {
            public boolean enabled = false;
            /** Real seconds of a full in-game day. */
            public float dayLengthSeconds = 600f;
            /** Time of day the map starts at, normalized to {@code [0..1)}: 0.0 = midnight, 0.5 = noon. */
            public float startTime = 0.5f;
            public List<Keyframe> keyframes = new java.util.ArrayList<>();

            /**
             * Ambient multiplier at one point of the day. The colour multiplies the map's base
             * {@link AmbientColor}, so a map keeps its own tint across the whole cycle.
             */
            public static class Keyframe {
                public float time;
                public float r = 1f, g = 1f, b = 1f;
                public float brightness = 1f;
            }
        }

        /**
         * Weather of this map. {@code NONE} by default, so a map that says nothing gets no
         * simulation and no drawing at all.
         */
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Weather {
            public pl.shooter.engine.graphics.WeatherType type =
                    pl.shooter.engine.graphics.WeatherType.NONE;
            /** How heavy the weather is, {@code [0..1]}. */
            public float intensity = 0f;
            /** Horizontal wind in pixels per second (negative blows left). */
            public float windX = 0f;
            /** Vertical wind in pixels per second, added to the fall speed. */
            public float windY = 0f;
            /** Size of the particle pool; the intensity activates a fraction of it. */
            public int maxParticles = 1200;
            public Fog fog = new Fog();
            public Audio audio = new Audio();

            /** Looping ambience played while this weather is active. */
            public static class Audio {
                /** Ambience path; {@code null} keeps the weather silent. */
                public String loop = null;
                /** Volume at {@code intensity == 1}; the played volume scales with intensity. */
                public float volume = 0.6f;
            }

            /** Colour and opacity of the {@code FOG} haze. */
            public static class Fog {
                public float r = 0.72f, g = 0.75f, b = 0.8f;
                /** Opacity at {@code intensity == 1}; the actual value scales with intensity. */
                public float density = 0.55f;
            }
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
