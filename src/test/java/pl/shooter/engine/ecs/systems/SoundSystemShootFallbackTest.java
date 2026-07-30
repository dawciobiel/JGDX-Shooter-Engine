package pl.shooter.engine.ecs.systems;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.assets.AudioService;
import pl.shooter.engine.config.models.AudioConfig;
import pl.shooter.engine.config.models.PlayerConfig;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.events.BulletFiredEvent;
import pl.shooter.engine.events.EventBus;

import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Covers the global shoot-sound fallback used when a weapon declares no {@code shootSound}.
 * <p>
 * The bug this pins down was in the argument, not the logic: {@code resolveAudioPath} appends the
 * name to {@code audio/<category>/global/}, while the file sits two levels deeper in
 * {@code weapons/default/}. A bare {@code "shoot.wav"} therefore resolved to {@code null} and the
 * fallback silently played nothing.
 */
class SoundSystemShootFallbackTest {

    /** Where the file actually lives, relative to audio/sfx/global/. */
    private static final String FALLBACK_NAME = "weapons/default/shoot.wav";
    private static final String RESOLVED = "assets/audio/sfx/global/weapons/default/shoot.wav";

    private AssetService assetService;
    private AudioService audioService;
    private EventBus eventBus;
    private EntityManager entityManager;

    @BeforeEach
    void setUp() {
        assetService = mock(AssetService.class);
        audioService = mock(AudioService.class);
        eventBus = new EventBus();
        // Mirror the repository: only the real subpath resolves, anything else comes back null.
        when(assetService.resolveAudioPath(eq(FALLBACK_NAME), eq("sfx"), eq(null))).thenReturn(RESOLVED);

        entityManager = new EntityManager();
        new SoundSystem(entityManager, eventBus, audioService, assetService, new PlayerConfig(), new AudioConfig());
    }

    /** A shooter carrying the given weapon, so the fallback can see what fired. */
    private pl.shooter.engine.ecs.Entity shooterWith(WeaponComponent weapon) {
        pl.shooter.engine.ecs.Entity entity = entityManager.createEntity();
        entityManager.addComponent(entity, weapon);
        return entity;
    }

    private WeaponComponent firearm() {
        WeaponComponent weapon = new WeaponComponent();
        weapon.id = "glock_17";
        weapon.ammoId = "9mm_regular";
        return weapon;
    }

    private WeaponComponent blade() {
        WeaponComponent weapon = new WeaponComponent();
        weapon.id = "machete_karczownik";
        weapon.ammoId = "blade";
        weapon.consumesAmmo = false;
        return weapon;
    }

    @Test
    void aBladeDoesNotBorrowTheDefaultGunshot() {
        // It was doing exactly that: a blade fires a projectile like any other weapon, declares no
        // shootSound, and fell through to the default — so a machete swing sounded like a pistol.
        eventBus.publish(new BulletFiredEvent(shooterWith(blade()), null, null));

        verify(audioService, never()).playSound(anyString(), anyFloat());
    }

    @Test
    void aBladeStillPlaysASoundOfItsOwnWhenItHasOne() {
        // The guard refuses the borrowed default, not the blade's own sound — which is what the real
        // recordings will use once they exist.
        String own = "assets/audio/entities/weapons/machete_karczownik/swing.wav";
        com.badlogic.gdx.Files files = mock(com.badlogic.gdx.Files.class);
        com.badlogic.gdx.files.FileHandle present = mock(com.badlogic.gdx.files.FileHandle.class);
        when(present.exists()).thenReturn(true);
        when(files.internal(anyString())).thenReturn(present);
        com.badlogic.gdx.Files original = com.badlogic.gdx.Gdx.files;
        com.badlogic.gdx.Gdx.files = files;
        try {
            eventBus.publish(new BulletFiredEvent(shooterWith(blade()), own, null));
            verify(audioService).playSound(eq(own), anyFloat());
        } finally {
            com.badlogic.gdx.Gdx.files = original;
        }
    }

    @Test
    void aFirearmWithNoSoundOfItsOwnStillGetsTheDefault() {
        // The guard has to be specific to weapons that spend nothing, or it would silence the ten
        // firearms that rely on the default.
        eventBus.publish(new BulletFiredEvent(shooterWith(firearm()), null, null));

        verify(audioService).playSound(eq(RESOLVED), anyFloat());
    }

    /** A shot from a weapon with no own sound: no shooter entity, no per-weapon path. */
    private void fireWithoutWeaponSound() {
        eventBus.publish(new BulletFiredEvent(null, null, null));
    }

    @Test
    void asksForTheFallbackUnderTheWeaponsDefaultSubpath() {
        // This is the actual regression guard — a bare "shoot.wav" would resolve to nothing.
        fireWithoutWeaponSound();

        verify(assetService).resolveAudioPath(FALLBACK_NAME, "sfx", null);
    }

    @Test
    void playsTheResolvedFallback() {
        fireWithoutWeaponSound();

        verify(audioService).playSound(eq(RESOLVED), anyFloat());
    }

    @Test
    void staysSilentWhenTheFallbackCannotBeResolved() {
        AssetService missing = mock(AssetService.class);
        when(missing.resolveAudioPath(anyString(), anyString(), eq(null))).thenReturn(null);
        AudioService audio = mock(AudioService.class);
        EventBus bus = new EventBus();
        new SoundSystem(new EntityManager(), bus, audio, missing, new PlayerConfig(), new AudioConfig());

        bus.publish(new BulletFiredEvent(null, null, null));

        verify(audio, never()).playSound(anyString(), anyFloat());
    }
}
