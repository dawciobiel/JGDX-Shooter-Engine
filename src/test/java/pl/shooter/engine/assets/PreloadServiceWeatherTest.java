package pl.shooter.engine.assets;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.world.MapData;
import pl.shooter.engine.world.MapMetadata;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Covers preloading of {@code render.weather.audio.loop}. The weather loop is driven by
 * {@code WeatherSystem} instead of the soundscape, so it needs its own entry in
 * {@link PreloadService} — without it the file decodes on the first {@code playLoop},
 * which stalls gameplay because {@link AudioService} keeps whole decoded clips in memory.
 */
class PreloadServiceWeatherTest {

    private static final String LOOP = "audio/ambience/weather/rain_loop.wav";
    private static final String RESOLVED = "assets/" + LOOP;

    private AssetService assetService;
    private AudioService audioService;
    private PrefabService prefabService;

    @BeforeAll
    static void stubGdxFiles() {
        // Taunt discovery scans a directory through Gdx.files; there is no libGDX backend in tests,
        // so hand it a handle that reports the directory as absent.
        FileHandle missing = mock(FileHandle.class);
        when(missing.exists()).thenReturn(false);
        Files files = mock(Files.class);
        when(files.internal(anyString())).thenReturn(missing);
        Gdx.files = files;
    }

    @BeforeEach
    void setUp() {
        assetService = mock(AssetService.class);
        audioService = mock(AudioService.class);
        prefabService = mock(PrefabService.class);
        // Only the weather loop exists on disk; everything else (terrain loops, global fallbacks)
        // resolves to null, exactly as it does in the repository today.
        when(assetService.resolvePath(eq(LOOP), anyString())).thenReturn(RESOLVED);
    }

    private MapData mapWithWeatherLoop(String loop) {
        MapData data = new MapData();
        data.metadata = new MapMetadata();
        data.metadata.render.weather.audio.loop = loop;
        return data;
    }

    @Test
    void preloadsTheWeatherLoop() {
        PreloadService.preloadMapAssets(mapWithWeatherLoop(LOOP), assetService, audioService, prefabService);

        verify(audioService).loadSound(RESOLVED);
    }

    @Test
    void resolvesTheWeatherLoopTheSameWayAmbientSoundSystemDoes() {
        // AmbientSoundSystem.setWeatherLoop resolves against "audio/ambience" and AudioService keys
        // its cache by the resolved path, so preloading under any other form would cache a second
        // entry and leave the loop to decode during play anyway.
        PreloadService.preloadMapAssets(mapWithWeatherLoop(LOOP), assetService, audioService, prefabService);

        verify(assetService).resolvePath(LOOP, "audio/ambience");
    }

    @Test
    void loadsNothingWhenTheMapDeclaresNoWeatherAudio() {
        PreloadService.preloadMapAssets(mapWithWeatherLoop(null), assetService, audioService, prefabService);

        verify(audioService, never()).loadSound(anyString());
    }
}
