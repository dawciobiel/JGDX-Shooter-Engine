package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.MathUtils;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.assets.AudioService;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.TerrainChangeEvent;
import pl.shooter.engine.events.TriggerEvent;
import pl.shooter.engine.world.Tile;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.world.MapMetadata;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages background ambiance based on terrain, trigger zones, and map soundscape.
 * Updated to use resolved paths and handle cleanup.
 */
public class AmbientSoundSystem extends GameSystem {
    private final AudioService audioService;
    private final AssetService assetService;
    private final Map<String, Long> activeLoops = new HashMap<>();
    private String currentMusicPath = null;
    private long currentMusicId = -1;
    /** Weather loop, kept apart from {@link #activeLoops} so zone triggers cannot silence it. */
    private String weatherLoopPath = null;
    private long weatherLoopId = -1;

    private MapMetadata.AudioSettings.Soundscape soundscapeConfig;
    private final List<Float> randomEventTimers = new ArrayList<>();

    public AmbientSoundSystem(EntityManager entityManager, EventBus eventBus, AudioService audioService, AssetService assetService) {
        super(entityManager);
        this.audioService = audioService;
        this.assetService = assetService;

        eventBus.subscribe(TerrainChangeEvent.class, this::handleTerrainChange);
        eventBus.subscribe(TriggerEvent.class, this::handleTrigger);
    }

    /**
     * Drives the weather loop (rain, wind). Called by {@link WeatherSystem} whenever the requested
     * sound or its volume changes.
     *
     * <p>Tracked separately from the map's soundscape and terrain ambience: weather is not tied to a
     * zone, so an {@code AMBIENT_STOP} trigger must not silence it. Re-requesting the same path only
     * adjusts the volume instead of restarting the loop, which would produce an audible click every
     * time the intensity changed.
     *
     * @param path   ambience path, or {@code null} / empty to stop the weather loop
     * @param volume {@code [0..1]}; a non-positive value stops the loop
     */
    public void setWeatherLoop(String path, float volume) {
        if (path == null || path.isEmpty() || volume <= 0f) {
            stopWeatherLoop();
            return;
        }

        String resolved = assetService.resolvePath(path, "audio/ambience");
        if (resolved == null) {
            EngineLoggers.ENGINE.warn("Weather audio asset not found: {}", path);
            stopWeatherLoop();
            return;
        }

        if (resolved.equals(weatherLoopPath)) {
            if (weatherLoopId != -1) {
                audioService.setInstanceVolume(resolved, weatherLoopId, volume);
            }
            return;
        }

        stopWeatherLoop();
        weatherLoopId = audioService.playLoop(resolved, volume);
        weatherLoopPath = weatherLoopId == -1 ? null : resolved;
        EngineLoggers.ENGINE.debug("Weather loop started: {} at volume {}", resolved, volume);
    }

    private void stopWeatherLoop() {
        if (weatherLoopPath != null) {
            audioService.stopInstance(weatherLoopPath, weatherLoopId);
            weatherLoopPath = null;
            weatherLoopId = -1;
        }
    }

    public void setSoundscape(MapMetadata.AudioSettings.Soundscape config) {
        this.soundscapeConfig = config;
        this.randomEventTimers.clear();
        
        if (config == null) return;

        // 1. Start global loops
        for (MapMetadata.AudioSettings.Soundscape.AmbientLoop loop : config.loops) {
            startAmbiance(loop.path, loop.volume, true);
        }

        // 2. Init random event timers
        for (MapMetadata.AudioSettings.Soundscape.RandomAmbientEvent event : config.randomEvents) {
            randomEventTimers.add(MathUtils.random(event.minInterval, event.maxInterval));
        }
    }

    @Override
    public void update(float deltaTime) {
        if (soundscapeConfig == null) return;

        for (int i = 0; i < soundscapeConfig.randomEvents.size(); i++) {
            float timer = randomEventTimers.get(i) - deltaTime;
            if (timer <= 0) {
                MapMetadata.AudioSettings.Soundscape.RandomAmbientEvent event = soundscapeConfig.randomEvents.get(i);
                String resolved = assetService.resolvePath(event.path, "audio/ambience");
                if (resolved != null) {
                    audioService.playSound(resolved, event.volume);
                }
                timer = MathUtils.random(event.minInterval, event.maxInterval);
            }
            randomEventTimers.set(i, timer);
        }
    }

    private void handleTerrainChange(TerrainChangeEvent event) {
        stopAmbiance(getAmbianceForTile(event.oldTile));
        startAmbiance(getAmbianceForTile(event.newTile), 0.5f, true);
    }

    private void handleTrigger(TriggerEvent event) {
        if (event.type == null) return;
        switch (event.type) {
            case AMBIENT_PLAY:
                if (event.state == TriggerEvent.State.ENTER) {
                    startAmbiance(event.value, event.volume, event.isLooping);
                } else {
                    stopAmbiance(event.value);
                }
                break;
            case AMBIENT_STOP:
                if (event.state == TriggerEvent.State.ENTER) {
                    stopAllAmbiance();
                }
                break;
            case MUSIC_PLAY:
                if (event.state == TriggerEvent.State.ENTER) {
                    playMusic(event.value, event.volume, event.isLooping);
                }
                break;
            case MUSIC_STOP:
                if (event.state == TriggerEvent.State.ENTER) {
                    stopMusic();
                }
                break;
            case TRAP:
                if (event.state == TriggerEvent.State.ENTER) {
                    audioService.playSound(assetService.resolvePath("audio/sfx/traps/trigger.wav", "audio/sfx"), 1.0f);
                }
                break;
        }
    }

    /**
     * Terrain ambience, keyed by tile. The names are a contract — they are written here rather than
     * in configuration — and the paths must be given from the assets root, because
     * {@code resolvePath} ignores its second argument and only tries the value as-is and then with
     * the {@code assets/} prefix. The files themselves are not in the repository yet, so these
     * resolve to {@code null} for now and the terrain stays silent.
     */
    private String getAmbianceForTile(Tile tile) {
        if (tile == null) return null;
        return switch (tile) {
            case WATER -> assetService.resolvePath("audio/ambience/water_loop.wav", "audio/ambience");
            case MUD -> assetService.resolvePath("audio/ambience/mud_loop.wav", "audio/ambience");
            case METAL -> assetService.resolvePath("audio/ambience/metal_loop.wav", "audio/ambience");
            case FIRE -> assetService.resolvePath("audio/ambience/fire_loop.wav", "audio/ambience");
            default -> null;
        };
    }

    private void startAmbiance(String path, float volume, boolean loop) {
        if (path == null) return;
        String resolved = assetService.resolvePath(path, "audio/ambience");
        if (activeLoops.containsKey(resolved)) return;

        long id;
        if (loop) {
            id = audioService.playLoop(resolved, volume);
        } else {
            id = audioService.playSound(resolved, volume);
        }
        
        if (id != -1 && loop) {
            activeLoops.put(resolved, id);
        }
    }

    private void stopAmbiance(String path) {
        if (path == null) return;
        String resolved = assetService.resolvePath(path, "audio/ambience");
        Long id = activeLoops.remove(resolved);
        if (id != null) audioService.stopInstance(resolved, id);
    }

    private void stopAllAmbiance() {
        for (String path : activeLoops.keySet()) {
            audioService.stopAllInstances(path);
        }
        activeLoops.clear();
    }

    /**
     * Starts the map's background music, declared as {@code audio.backgroundMusic} in the map
     * metadata. Unlike the {@code MUSIC_PLAY} trigger this needs no zone — it runs from the moment
     * the map loads, and always loops, because a track that plays once would leave the rest of the
     * session silent. A {@code null} path stops whatever is playing, so a map without music is
     * silent even when the previous map had some.
     */
    public void setBackgroundMusic(String path, float volume) {
        if (path == null || path.isEmpty() || volume <= 0f) {
            stopMusic();
            return;
        }
        playMusic(path, volume, true);
    }

    private void playMusic(String path, float volume, boolean loop) {
        if (path == null) return;
        String resolved = assetService.resolvePath(path, "audio/music");
        
        if (resolved == null) {
            EngineLoggers.COMBAT.error("Failed to resolve music asset: {}", path);
            return;
        }
        
        if (resolved.equals(currentMusicPath)) return;
        
        stopMusic();

        currentMusicPath = resolved;
        if (loop) {
            currentMusicId = audioService.playLoop(resolved, volume);
        } else {
            currentMusicId = audioService.playSound(resolved, volume);
        }
    }

    private void stopMusic() {
        if (currentMusicPath != null) {
            audioService.stopAllInstances(currentMusicPath);
            currentMusicPath = null;
            currentMusicId = -1;
        }
    }

    @Override
    public void dispose() {
        Gdx.app.debug("AmbientSoundSystem", "Disposing AmbientSoundSystem, stopping " + activeLoops.size() + " loops");
        stopAllAmbiance();
        stopMusic();
        stopWeatherLoop();
    }
}
