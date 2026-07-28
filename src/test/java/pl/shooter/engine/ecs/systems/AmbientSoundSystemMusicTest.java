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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Covers {@link AmbientSoundSystem#setBackgroundMusic(String, float)} — the map's own music, taken
 * from {@code audio.backgroundMusic} and started on load rather than by walking into a trigger zone.
 */
class AmbientSoundSystemMusicTest {

    private static final String TRACK = "audio/music/fato_shadow_-_rockstar.mp3";
    private static final String OTHER = "audio/music/stone_fortress.ogg";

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
        when(audioService.playLoop(anyString(), anyFloat())).thenReturn(11L);

        system = new AmbientSoundSystem(new EntityManager(), new EventBus(), audioService, assetService);
    }

    @Test
    void startsTheTrackLooping() {
        // One-shot playback would leave the rest of the session silent, so map music always loops.
        system.setBackgroundMusic(TRACK, 0.3f);

        verify(audioService).playLoop(TRACK, 0.3f);
        verify(audioService, never()).playSound(anyString(), anyFloat());
    }

    @Test
    void aMapWithoutMusicSilencesWhateverWasPlaying() {
        // Systems are per-map, but a null path must still stop the track rather than leave it running.
        system.setBackgroundMusic(TRACK, 0.3f);
        system.setBackgroundMusic(null, 0.3f);

        verify(audioService).stopAllInstances(TRACK);
    }

    @Test
    void zeroVolumePlaysNothingInsteadOfSilentAudio() {
        system.setBackgroundMusic(TRACK, 0f);

        verify(audioService, never()).playLoop(anyString(), anyFloat());
    }

    @Test
    void switchingTracksStopsThePreviousOne() {
        system.setBackgroundMusic(TRACK, 0.3f);
        system.setBackgroundMusic(OTHER, 0.3f);

        verify(audioService).stopAllInstances(TRACK);
        verify(audioService).playLoop(OTHER, 0.3f);
    }

    @Test
    void repeatingTheSameTrackDoesNotRestartIt() {
        system.setBackgroundMusic(TRACK, 0.3f);
        system.setBackgroundMusic(TRACK, 0.3f);

        verify(audioService, times(1)).playLoop(TRACK, 0.3f);
    }

    @Test
    void disposingStopsTheMusic() {
        system.setBackgroundMusic(TRACK, 0.3f);
        system.dispose();

        verify(audioService).stopAllInstances(TRACK);
    }
}
