package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.assets.AudioService;
import pl.shooter.engine.config.models.AudioConfig;
import pl.shooter.engine.config.models.PlayerConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.SoundComponent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.PickupEvent;

import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Covers the pickup sound now being read from the <b>item</b> rather than played from one global file.
 * <p>
 * Every pickup used to sound identical — medkit, ammo, weapon and health all played
 * {@code audio/sfx/global/pickup.wav}. The obstacle was not the sound system but the order of two
 * statements: {@code ItemPickupSystem} removed the item before publishing, and
 * {@code EntityManager.removeEntity} drops components synchronously, so by delivery there was nothing
 * left to read. {@code ItemPickupSystem} publishes first now, and {@code PickupEvent} carries the item.
 */
class SoundSystemPickupTest {

    private static final String MEDKIT = "assets/audio/entities/pickups/medkit/pickup.wav";
    private static final String AMMO = "assets/audio/entities/pickups/9mm_std/pickup.wav";

    private Files originalFiles;
    private EntityManager entityManager;
    private EventBus eventBus;
    private AudioService audioService;

    @BeforeEach
    void setUp() {
        originalFiles = Gdx.files;
        FileHandle present = mock(FileHandle.class);
        when(present.exists()).thenReturn(true);
        Files files = mock(Files.class);
        when(files.internal(anyString())).thenReturn(present);
        Gdx.files = files;

        entityManager = new EntityManager();
        eventBus = new EventBus();
        audioService = mock(AudioService.class);
        when(audioService.getDuration(anyString())).thenReturn(0.8f);

        new SoundSystem(entityManager, eventBus, audioService, mock(AssetService.class), new PlayerConfig(), new AudioConfig());
    }

    @AfterEach
    void tearDown() {
        Gdx.files = originalFiles;
    }

    private Entity itemSounding(String path) {
        Entity item = entityManager.createEntity();
        SoundComponent sound = new SoundComponent();
        sound.addSound(SoundComponent.Action.PICKUP, path);
        entityManager.addComponent(item, sound);
        return item;
    }

    private Entity player() {
        return entityManager.createEntity();
    }

    @Test
    void playsTheSoundDeclaredByTheItem() {
        eventBus.publish(new PickupEvent(player(), itemSounding(MEDKIT)));

        verify(audioService).playSound(eq(MEDKIT), anyFloat(), anyFloat());
    }

    @Test
    void differentItemsSoundDifferent() {
        // The whole point. Before this, both of these played the same global file.
        eventBus.publish(new PickupEvent(player(), itemSounding(MEDKIT)));
        eventBus.publish(new PickupEvent(player(), itemSounding(AMMO)));

        verify(audioService).playSound(eq(MEDKIT), anyFloat(), anyFloat());
        verify(audioService).playSound(eq(AMMO), anyFloat(), anyFloat());
    }

    @Test
    void readsTheItemNotThePicker() {
        // A player carrying its own sounds must not lend them to whatever it walks over.
        Entity picker = itemSounding("assets/audio/entities/player/taunt/evil_laugh.wav");
        eventBus.publish(new PickupEvent(picker, itemSounding(MEDKIT)));

        verify(audioService).playSound(eq(MEDKIT), anyFloat(), anyFloat());
        verify(audioService, never()).playSound(
                eq("assets/audio/entities/player/taunt/evil_laugh.wav"), anyFloat(), anyFloat());
    }

    @Test
    void anItemDeclaringNothingIsSilent() {
        // No global fallback exists any more, and that is deliberate: a shared sound covering for a
        // missing declaration is exactly what made every pickup sound the same.
        // SoundDeclarationFilesTest is what stops a real prefab reaching this state.
        eventBus.publish(new PickupEvent(player(), entityManager.createEntity()));

        verify(audioService, never()).playSound(anyString(), anyFloat(), anyFloat());
    }

    @Test
    void anEventWithoutAnItemIsHarmless() {
        eventBus.publish(new PickupEvent(player(), null));

        verify(audioService, never()).playSound(anyString(), anyFloat(), anyFloat());
    }
}
