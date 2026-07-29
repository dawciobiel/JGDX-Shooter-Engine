package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.assets.AudioService;
import pl.shooter.engine.config.models.PlayerConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.events.EmptyWeaponEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.ReloadEvent;

import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Covers the shared defaults for the dry-fire click and the reload.
 * <p>
 * Ten of the fifteen weapon prefabs declare neither sound, so both actions were silent for most of the
 * arsenal — while {@code reload.wav} and {@code empty_weapon.wav} sat in
 * {@code audio/sfx/global/weapons/default/} with no consumer in the codebase at all. Two halves of the
 * same gap, neither visible in a log.
 * <p>
 * Both sounds belong to the <b>weapon</b>, not to whoever holds it: a dry-fire click is a property of
 * the mechanism. That is why {@code EMPTY_CLICK} was dropped from {@code SoundComponent.Action} rather
 * than given a consumer.
 */
class SoundSystemWeaponFallbackTest {

    /** Names as passed to resolveAudioPath — the subpath is part of them, which is the usual trap. */
    private static final String EMPTY_NAME = "weapons/default/empty_weapon.wav";
    private static final String RELOAD_NAME = "weapons/default/reload.wav";
    private static final String EMPTY_RESOLVED = "assets/audio/sfx/global/weapons/default/empty_weapon.wav";
    private static final String RELOAD_RESOLVED = "assets/audio/sfx/global/weapons/default/reload.wav";

    private static final String OWN_EMPTY = "assets/audio/entities/weapons/flamethrower/empty_weapon.wav";
    private static final String OWN_RELOAD = "assets/audio/entities/weapons/flamethrower/reload.wav";

    private Files originalFiles;
    private EntityManager entityManager;
    private EventBus eventBus;
    private AudioService audioService;
    private AssetService assetService;

    @BeforeEach
    void setUp() {
        originalFiles = Gdx.files;
        entityManager = new EntityManager();
        eventBus = new EventBus();
        audioService = mock(AudioService.class);
        assetService = mock(AssetService.class);

        // Mirror the repository: only the real subpath resolves, a bare name comes back null.
        when(assetService.resolveAudioPath(eq(EMPTY_NAME), eq("sfx"), eq(null))).thenReturn(EMPTY_RESOLVED);
        when(assetService.resolveAudioPath(eq(RELOAD_NAME), eq("sfx"), eq(null))).thenReturn(RELOAD_RESOLVED);

        new SoundSystem(entityManager, eventBus, audioService, assetService, new PlayerConfig());
    }

    @AfterEach
    void tearDown() {
        Gdx.files = originalFiles;
    }

    /** Makes exactly the listed paths exist on disk, as far as the system can tell. */
    private void filesPresent(String... paths) {
        Files files = mock(Files.class);
        FileHandle missing = mock(FileHandle.class);
        when(missing.exists()).thenReturn(false);
        when(files.internal(anyString())).thenReturn(missing);
        for (String path : paths) {
            FileHandle present = mock(FileHandle.class);
            when(present.exists()).thenReturn(true);
            when(files.internal(path)).thenReturn(present);
        }
        Gdx.files = files;
    }

    /** A firearm: it has a magazine, so running it dry is a thing that can happen to it. */
    private Entity weapon(String emptySound, String reloadSound) {
        Entity entity = entityManager.createEntity();
        WeaponComponent weapon = new WeaponComponent();
        weapon.magazineSize = 10;
        weapon.emptySound = emptySound;
        weapon.reloadSound = reloadSound;
        entityManager.addComponent(entity, weapon);
        return entity;
    }

    /** A blade: weapon_melee_base.json declares no magazineSize, so it defaults to zero. */
    private Entity bladeWeapon() {
        Entity entity = entityManager.createEntity();
        WeaponComponent weapon = new WeaponComponent();
        weapon.id = "machete_karczownik";
        entityManager.addComponent(entity, weapon);
        return entity;
    }

    @Test
    void aWeaponWithNoClickOfItsOwnUsesTheDefault() {
        // The regression this closes: ten of fifteen weapons are in exactly this state.
        filesPresent();
        eventBus.publish(new EmptyWeaponEvent(weapon(null, null)));

        verify(audioService).playSound(eq(EMPTY_RESOLVED), anyFloat());
    }

    @Test
    void aWeaponWithNoReloadSoundOfItsOwnUsesTheDefault() {
        filesPresent();
        eventBus.publish(new ReloadEvent(weapon(null, null)));

        verify(audioService).playSound(eq(RELOAD_RESOLVED), anyFloat());
    }

    @Test
    void aWeaponsOwnClickWinsOverTheDefault() {
        filesPresent(OWN_EMPTY);
        eventBus.publish(new EmptyWeaponEvent(weapon(OWN_EMPTY, null)));

        verify(audioService).playSound(eq(OWN_EMPTY), anyFloat());
        verify(audioService, never()).playSound(eq(EMPTY_RESOLVED), anyFloat());
    }

    @Test
    void aWeaponsOwnReloadSoundWinsOverTheDefault() {
        filesPresent(OWN_RELOAD);
        eventBus.publish(new ReloadEvent(weapon(null, OWN_RELOAD)));

        verify(audioService).playSound(eq(OWN_RELOAD), anyFloat());
        verify(audioService, never()).playSound(eq(RELOAD_RESOLVED), anyFloat());
    }

    @Test
    void aDeclaredPathThatDoesNotExistFallsBackRatherThanGoingSilent() {
        // Three weapon prefabs point at recordings that were never made — c4, grenade_launcher and
        // landmine. They should click like anything else instead of being quietly mute.
        filesPresent();
        eventBus.publish(new EmptyWeaponEvent(weapon("assets/audio/entities/weapons/c4/empty_weapon.wav", null)));

        verify(audioService).playSound(eq(EMPTY_RESOLVED), anyFloat());
    }

    @Test
    void anEntityWithoutAWeaponStillGetsTheDefaultClick() {
        // EmptyWeaponEvent means a trigger was pulled on nothing; the click does not depend on the
        // component being readable.
        filesPresent();
        eventBus.publish(new EmptyWeaponEvent(entityManager.createEntity()));

        verify(audioService).playSound(eq(EMPTY_RESOLVED), anyFloat());
    }

    @Test
    void staysSilentWhenEvenTheDefaultCannotBeResolved() {
        filesPresent();
        when(assetService.resolveAudioPath(eq(EMPTY_NAME), eq("sfx"), eq(null))).thenReturn(null);

        eventBus.publish(new EmptyWeaponEvent(weapon(null, null)));

        verify(audioService, never()).playSound(anyString(), anyFloat());
    }

    @Test
    void aWeaponWithNoMagazineNeverClicks() {
        // Not hypothetical: a machete sits permanently at magazineAmmo 0, so CombatSystem routes every
        // trigger pull into the empty-click branch. Before the default existed that was inaudible; with
        // it, a blade would click like a dry pistol on every swing.
        filesPresent();
        eventBus.publish(new EmptyWeaponEvent(bladeWeapon()));

        verify(audioService, never()).playSound(anyString(), anyFloat());
    }

    @Test
    void aWeaponWithNoMagazineStillReloadsAudibly() {
        // The guard is specific to the click. Nothing about a missing magazine says a reload — if one is
        // ever triggered — should be silent, and blanket-muting the weapon would be the wrong shape.
        filesPresent();
        eventBus.publish(new ReloadEvent(bladeWeapon()));

        verify(audioService).playSound(eq(RELOAD_RESOLVED), anyFloat());
    }

    @Test
    void asksForTheDefaultsUnderTheWeaponsDefaultSubpath() {
        // resolveAudioPath appends the whole name to audio/sfx/global/, and these files live two levels
        // deeper. A bare "empty_weapon.wav" resolves to null — the exact bug that kept the default
        // shot sound silent until it was fixed.
        filesPresent();
        eventBus.publish(new EmptyWeaponEvent(weapon(null, null)));
        eventBus.publish(new ReloadEvent(weapon(null, null)));

        verify(assetService).resolveAudioPath(EMPTY_NAME, "sfx", null);
        verify(assetService).resolveAudioPath(RELOAD_NAME, "sfx", null);
    }
}
