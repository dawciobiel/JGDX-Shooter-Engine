package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.assets.AudioService;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.events.EventBus;

import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * Covers {@link AmbientSoundSystem#setWeatherLoop(String, float)} — the weather loop must start once,
 * follow the volume without restarting, and stop when the weather goes away.
 */
class AmbientSoundSystemWeatherTest {

    private static final String RAIN = "audio/ambience/rain_loop.wav";
    private static final String WIND = "audio/ambience/wind_loop.wav";

    private AudioService audioService;
    private AmbientSoundSystem system;

    @BeforeAll
    static void stubGdxApp() {
        // The system logs through Gdx.app when disposing; there is no libGDX backend in tests.
        Gdx.app = mock(Application.class);
    }

    @BeforeEach
    void setUp() {
        audioService = mock(AudioService.class);
        AssetService assetService = mock(AssetService.class);
        // The real resolver looks the file up on disk; here every path resolves to itself.
        when(assetService.resolvePath(anyString(), anyString())).thenAnswer(call -> call.getArgument(0));
        when(audioService.playLoop(anyString(), anyFloat())).thenReturn(7L);

        system = new AmbientSoundSystem(new EntityManager(), new EventBus(), audioService, assetService);
    }

    @Test
    void startsTheLoopOnFirstRequest() {
        system.setWeatherLoop(RAIN, 0.5f);

        verify(audioService).playLoop(RAIN, 0.5f);
    }

    @Test
    void repeatingTheSameRequestDoesNotRestartTheLoop() {
        system.setWeatherLoop(RAIN, 0.5f);
        system.setWeatherLoop(RAIN, 0.5f);

        verify(audioService, times(1)).playLoop(RAIN, 0.5f);
    }

    @Test
    void aVolumeChangeAdjustsTheRunningLoopInsteadOfRestartingIt() {
        system.setWeatherLoop(RAIN, 0.2f);
        system.setWeatherLoop(RAIN, 0.8f);

        verify(audioService, times(1)).playLoop(eq(RAIN), anyFloat());
        verify(audioService).setInstanceVolume(RAIN, 7L, 0.8f);
    }

    @Test
    void switchingWeatherStopsTheOldLoopAndStartsTheNewOne() {
        system.setWeatherLoop(RAIN, 0.5f);
        system.setWeatherLoop(WIND, 0.4f);

        verify(audioService).stopInstance(RAIN, 7L);
        verify(audioService).playLoop(WIND, 0.4f);
    }

    @Test
    void aNullPathStopsTheLoop() {
        system.setWeatherLoop(RAIN, 0.5f);
        system.setWeatherLoop(null, 0.5f);

        verify(audioService).stopInstance(RAIN, 7L);
    }

    @Test
    void zeroVolumeStopsTheLoopInsteadOfPlayingSilence() {
        system.setWeatherLoop(RAIN, 0.5f);
        system.setWeatherLoop(RAIN, 0f);

        verify(audioService).stopInstance(RAIN, 7L);
    }

    @Test
    void stoppingTwiceDoesNotStopAnythingTwice() {
        system.setWeatherLoop(RAIN, 0.5f);
        system.setWeatherLoop(null, 0f);
        system.setWeatherLoop(null, 0f);

        verify(audioService, times(1)).stopInstance(RAIN, 7L);
    }

    @Test
    void anUnresolvableAssetPlaysNothing() {
        AssetService missing = mock(AssetService.class);
        when(missing.resolvePath(anyString(), anyString())).thenReturn(null);
        AudioService audio = mock(AudioService.class);
        AmbientSoundSystem withMissingAsset =
                new AmbientSoundSystem(new EntityManager(), new EventBus(), audio, missing);

        withMissingAsset.setWeatherLoop(RAIN, 0.5f);

        verify(audio, never()).playLoop(anyString(), anyFloat());
        verifyNoMoreInteractions(audio);
    }

    @Test
    void aFailedPlaybackIsNotRememberedAsRunning() {
        when(audioService.playLoop(anyString(), anyFloat())).thenReturn(-1L);

        system.setWeatherLoop(RAIN, 0.5f);
        system.setWeatherLoop(null, 0f);

        // Nothing was playing, so nothing may be stopped — and a bogus id must never be used.
        verify(audioService, never()).stopInstance(anyString(), anyLong());
    }

    @Test
    void disposeStopsTheWeatherLoop() {
        system.setWeatherLoop(RAIN, 0.5f);

        system.dispose();

        verify(audioService).stopInstance(RAIN, 7L);
    }
}
