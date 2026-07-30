package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.assets.AudioService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.AudioConfig;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.models.PlayerConfig;
import pl.shooter.engine.config.models.RenderingConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.IntentComponent;
import pl.shooter.engine.ecs.components.SoundComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.events.EventBus;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.when;

/**
 * What one trigger pull sounds like, driven through the real {@link CombatSystem} rather than by
 * publishing events by hand.
 * <p>
 * That distinction is the whole point of this class. {@code CombatSystem} published
 * {@code BulletFiredEvent} from two places reachable from a single trigger pull — the update loop, and
 * {@code fireProjectile} by way of the {@code ShootEvent} it had just published on a synchronous bus —
 * so every gunshot in the game played its recording twice, a frame apart. No test caught it because
 * every test on this path published the event itself and counted what came back, which measures the
 * handler and never the caller. The only way to see it is to pull the trigger and count.
 */
class CombatSystemShotSoundTest {

    private static final String PROJECTILE_SOUND = "assets/audio/entities/weapons/grenade_launcher/shoot.wav";
    private static final String WEAPON_SOUND = "assets/audio/entities/weapons/shoot.wav";
    private static final String FALLBACK_NAME = "weapons/default/shoot.wav";
    private static final String FALLBACK_RESOLVED = "assets/audio/sfx/global/weapons/default/shoot.wav";

    private Files originalFiles;
    private EntityManager entityManager;
    private EventBus eventBus;
    private AudioService audioService;
    private EntityFactory entityFactory;
    private CombatSystem combat;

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
        entityFactory = mock(EntityFactory.class);

        AssetService assetService = mock(AssetService.class);
        when(assetService.resolveAudioPath(FALLBACK_NAME, "sfx", null)).thenReturn(FALLBACK_RESOLVED);

        ConfigService configService = mock(ConfigService.class);
        when(configService.getEngineConfig()).thenReturn(new EngineConfig());

        new SoundSystem(entityManager, eventBus, audioService, assetService, new PlayerConfig(), new AudioConfig());
        combat = new CombatSystem(entityManager, eventBus, entityFactory, configService,
                mock(PrefabService.class), null, new RenderingConfig());
    }

    @AfterEach
    void tearDown() {
        Gdx.files = originalFiles;
    }

    /** A weapon held by an entity that wants to shoot, ready to fire on the next update. */
    private WeaponComponent armedShooter(WeaponComponent.AttackType type) {
        WeaponComponent weapon = new WeaponComponent();
        weapon.id = "test_weapon";
        weapon.attackType = type;
        weapon.fireRate = 0f;
        weapon.magazineSize = 10;
        weapon.magazineAmmo = 10;
        weapon.maxRange = 500f;
        weapon.fireModes.put("primary", "entities/prefabs/PROJECTILE_probe/config.json");
        weapon.fireModes.put("damage", "10");

        Entity shooter = entityManager.createEntity();
        entityManager.addComponent(shooter, weapon);
        entityManager.addComponent(shooter, new TransformComponent());

        IntentComponent intent = new IntentComponent();
        intent.wantsToShoot = true;
        intent.targetX = 100f;
        intent.targetY = 0f;
        entityManager.addComponent(shooter, intent);
        return weapon;
    }

    /** Makes the factory hand back a projectile entity, optionally declaring its own shot sound. */
    private void projectileDeclares(String path) {
        Entity projectile = entityManager.createEntity();
        if (path != null) {
            SoundComponent sound = new SoundComponent();
            sound.addSound(SoundComponent.Action.SHOOT, path);
            entityManager.addComponent(projectile, sound);
        }
        when(entityFactory.createProjectile(anyString(), org.mockito.ArgumentMatchers.any(),
                anyFloat(), anyFloat(), anyFloat(), anyInt())).thenReturn(projectile);
    }

    /** Every path handed to the audio service this trigger pull, one-shots and loops alike. */
    private List<String> soundsPlayed() {
        return mockingDetails(audioService).getInvocations().stream()
                .filter(i -> i.getMethod().getName().startsWith("play"))
                .map(i -> i.getArgument(0).toString())
                .toList();
    }

    @Test
    void aProjectileWeaponIsHeardExactlyOnce() {
        // The regression this class exists for. Two publishes meant two plays of one file within a
        // frame, which is not a louder shot but a shot and its own echo.
        armedShooter(WeaponComponent.AttackType.PROJECTILE);
        projectileDeclares(PROJECTILE_SOUND);

        combat.update(1f);

        assertEquals(List.of(PROJECTILE_SOUND), soundsPlayed());
    }

    @Test
    void aRaycastWeaponIsHeardExactlyOnce() {
        // Raycast weapons doubled up by a different route: the update loop's BulletFiredEvent plus the
        // RaycastEvent that fireRaycast publishes for the beam.
        WeaponComponent weapon = armedShooter(WeaponComponent.AttackType.RAYCAST);
        weapon.shootSound = WEAPON_SOUND;

        combat.update(1f);

        assertEquals(List.of(WEAPON_SOUND), soundsPlayed());
    }

    @Test
    void aSustainedWeaponLoopsAndDoesNotAlsoFireOneShots() {
        // The lightning gun's own bug: the isSustained guard in SoundSystem never applied, because the
        // RaycastEvent path carries no shooter for it to inspect, so the loop and a per-shot sound
        // played on top of each other for as long as the trigger was held.
        WeaponComponent weapon = armedShooter(WeaponComponent.AttackType.LIGHTNING);
        weapon.shootSound = WEAPON_SOUND;
        weapon.isSustained = true;

        combat.update(1f);

        assertEquals(List.of(WEAPON_SOUND), soundsPlayed(), "expected the loop and nothing else");
        assertEquals(1, mockingDetails(audioService).getInvocations().stream()
                .filter(i -> i.getMethod().getName().equals("playLoop")).count(),
                "the sustained sound should be a loop, not a one-shot");
    }

    @Test
    void aBeamWithNoDeclaredSoundStaysSilentInsteadOfBorrowingTheDefault() {
        // Chain lightning publishes one of these per arc for the visuals alone, with no path. Treated as
        // "declares nothing", each link reached the shared default and fired a gunshot — so one trigger
        // pull produced a shot per chained target on top of everything else.
        eventBus.publish(new pl.shooter.engine.events.RaycastEvent(
                0f, 0f, 10f, 10f, null, "#00FFFF", 2f,
                pl.shooter.engine.events.RaycastEvent.Type.LIGHTNING));

        assertEquals(List.of(), soundsPlayed());
    }

    @Test
    void theProjectilesOwnSoundWinsOverTheWeapons() {
        // The point of the move: what a shot sounds like belongs to what leaves the barrel. The weapon's
        // path stays as the fallback for anything not migrated, so both are set here deliberately.
        WeaponComponent weapon = armedShooter(WeaponComponent.AttackType.PROJECTILE);
        weapon.shootSound = WEAPON_SOUND;
        projectileDeclares(PROJECTILE_SOUND);

        combat.update(1f);

        assertEquals(List.of(PROJECTILE_SOUND), soundsPlayed());
    }

    @Test
    void aProjectileWithNoSoundLeavesTheWeaponsPathInCharge() {
        WeaponComponent weapon = armedShooter(WeaponComponent.AttackType.PROJECTILE);
        weapon.shootSound = WEAPON_SOUND;
        projectileDeclares(null);

        combat.update(1f);

        assertEquals(List.of(WEAPON_SOUND), soundsPlayed());
    }

    @Test
    void aFirearmWithNothingDeclaredAnywhereStillGetsTheGlobalDefault() {
        armedShooter(WeaponComponent.AttackType.PROJECTILE);
        projectileDeclares(null);

        combat.update(1f);

        assertEquals(List.of(FALLBACK_RESOLVED), soundsPlayed());
    }

    @Test
    void aBladeStaysSilent() {
        // A blade fires a projectile like any other weapon and has no muzzle, so neither its projectile
        // nor the global default may speak for it. Until its own recordings arrive, silence is correct.
        WeaponComponent weapon = armedShooter(WeaponComponent.AttackType.PROJECTILE);
        weapon.consumesAmmo = false;
        weapon.magazineAmmo = 0;
        projectileDeclares(null);

        combat.update(1f);

        assertEquals(List.of(), soundsPlayed());
    }
}
