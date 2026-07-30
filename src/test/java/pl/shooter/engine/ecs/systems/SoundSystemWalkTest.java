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
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.SoundComponent;
import pl.shooter.engine.ecs.components.SoundDefinition;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.events.EventBus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Covers footsteps, which reuse the idle-vocalisation mechanism rather than introducing one.
 * <p>
 * A repeating randomised interval was rejected for {@code WALK} earlier, on the grounds that a fixed
 * cadence sounds the same whether the entity is sneaking or sprinting. Scaling the interval by speed
 * relative to the entity's own {@code baseSpeed} answers that for the cost of one division, which is why
 * the simple approach became viable — no animation markers, no step event, no new system.
 */
class SoundSystemWalkTest {

    private static final String STEP = "assets/audio/entities/player/step_1.wav";

    /** One footstep per second at normal speed, with no randomness, so counts are predictable. */
    private static final float CADENCE = 1.0f;

    /** What the default PlayerConfig applies on top: sfxVolume times masterVolume. */
    private static final float MIXER = new PlayerConfig().audio.sfxVolume * new PlayerConfig().audio.masterVolume;

    /**
     * Read from the config rather than written in, so retuning footsteps by ear does not fail these
     * tests — they are about the {@code volume} multiplier and the clamp, not about the weight's value.
     * That the weight is what it is belongs to {@code AudioConfigTest}.
     */
    private static final float WALK_WEIGHT = new AudioConfig().weights.walk;

    private Files originalFiles;
    private EntityManager entityManager;
    private AudioService audioService;
    private SoundSystem system;

    @BeforeEach
    void setUp() {
        // Captured once and only here. A test that wants a clean slate calls freshFixture(), not setUp():
        // re-running setUp() would capture the stub as the "original" and leave it installed after
        // tearDown, leaking a mocked Gdx.files into every test that runs later.
        originalFiles = Gdx.files;

        FileHandle present = mock(FileHandle.class);
        when(present.exists()).thenReturn(true);
        Files files = mock(Files.class);
        when(files.internal(anyString())).thenReturn(present);
        Gdx.files = files;

        freshFixture();
    }

    /** A new entity manager, sound system and call counter, leaving {@code Gdx.files} untouched. */
    private void freshFixture() {
        entityManager = new EntityManager();
        audioService = mock(AudioService.class);
        when(audioService.getDuration(anyString())).thenReturn(0.15f);

        system = new SoundSystem(entityManager, new EventBus(), audioService,
                mock(AssetService.class), new PlayerConfig(), new AudioConfig());
    }

    @AfterEach
    void tearDown() {
        Gdx.files = originalFiles;
    }

    private Entity walker(float baseSpeed) {
        Entity entity = entityManager.createEntity();

        SoundComponent sound = new SoundComponent();
        SoundDefinition step = new SoundDefinition(STEP);
        step.minInterval = CADENCE;
        step.maxInterval = CADENCE;
        sound.actions.put(SoundComponent.Action.WALK, step);
        entityManager.addComponent(entity, sound);

        VelocityComponent velocity = new VelocityComponent();
        velocity.baseSpeed = baseSpeed;
        entityManager.addComponent(entity, velocity);
        return entity;
    }

    private void moveAt(Entity entity, float speed) {
        entityManager.getComponent(entity, VelocityComponent.class).vx = speed;
    }

    private void advance(float seconds) {
        for (float elapsed = 0; elapsed < seconds; elapsed += 0.1f) {
            system.update(0.1f);
        }
    }

    private int stepsHeard() {
        return mockingDetails(audioService).getInvocations().stream()
                .filter(i -> i.getMethod().getName().equals("playSound"))
                .filter(i -> STEP.equals(i.getArgument(0)))
                .toList().size();
    }

    @Test
    void aDeclaredVolumeScalesTheActionsWeight() {
        // The lever for "too quiet" — a config change instead of a recompile.
        Entity walker = walker(100f);
        entityManager.getComponent(walker, SoundComponent.class)
                .definition(SoundComponent.Action.WALK).volume = 2f;
        moveAt(walker, 100f);

        advance(2f);

        // Twice the WALK weight, with the player's mixer scaling that down.
        verify(audioService, atLeast(1)).playSound(eq(STEP), eq(WALK_WEIGHT * 2f * MIXER), anyFloat());
    }

    @Test
    void aVolumeThatWouldExceedFullScaleIsClamped() {
        // libGDX ignores a volume above 1 silently, so without the clamp an over-eager config value
        // would look like it worked and simply stop having an effect.
        Entity walker = walker(100f);
        entityManager.getComponent(walker, SoundComponent.class)
                .definition(SoundComponent.Action.WALK).volume = 50f;
        moveAt(walker, 100f);

        advance(2f);

        // Clamped to 1 before the mixer, so the mixer can still bring it down — clamping after it
        // would make sfxVolume unable to reduce an over-eager declaration.
        verify(audioService, atLeast(1)).playSound(eq(STEP), eq(1.0f * MIXER), anyFloat());
    }

    @Test
    void aStandingEntityTakesNoSteps() {
        walker(100f);  // vx stays 0

        advance(10f);

        verify(audioService, never()).playSound(anyString(), anyFloat(), anyFloat());
    }

    @Test
    void aMovingEntityTakesSteps() {
        Entity walker = walker(100f);
        moveAt(walker, 100f);

        advance(10f);

        verify(audioService, atLeast(1)).playSound(eq(STEP), anyFloat(), anyFloat());
    }

    @Test
    void stepsStopWhenTheEntityStops() {
        Entity walker = walker(100f);
        moveAt(walker, 100f);
        advance(5f);
        int whileWalking = stepsHeard();

        moveAt(walker, 0f);
        advance(10f);

        assertEquals(whileWalking, stepsHeard(), "a stationary entity kept walking audibly");
    }

    @Test
    void movingFasterMeansMoreSteps() {
        // The reason the simple approach is acceptable at all: cadence follows speed.
        Entity slow = walker(100f);
        moveAt(slow, 50f);   // half its normal speed
        advance(20f);
        int slowSteps = stepsHeard();

        freshFixture();
        Entity fast = walker(100f);
        moveAt(fast, 200f);  // twice its normal speed
        advance(20f);
        int fastSteps = stepsHeard();

        assertTrue(fastSteps > slowSteps * 2,
                "expected clearly more steps when sprinting: " + fastSteps + " against " + slowSteps);
    }

    @Test
    void twoCreaturesWithDifferentNormalSpeedsStepAlikeAtTheirOwnPace() {
        // The rate is relative to each entity's own baseSpeed, so a shambler and a runner both sound
        // like they are walking normally when they are. Absolute speed would make the shambler crawl.
        Entity shambler = walker(100f);
        moveAt(shambler, 100f);
        advance(20f);
        int shamblerSteps = stepsHeard();

        freshFixture();
        Entity runner = walker(220f);
        moveAt(runner, 220f);
        advance(20f);
        int runnerSteps = stepsHeard();

        assertTrue(Math.abs(shamblerSteps - runnerSteps) <= 2,
                "same relative speed should give a similar cadence: " + shamblerSteps + " vs " + runnerSteps);
    }

    @Test
    void aCorpseDoesNotWalk() {
        // Velocity can linger on a body after death — knockback, or simply the last frame's value.
        Entity walker = walker(100f);
        moveAt(walker, 100f);
        HealthComponent health = new HealthComponent();
        health.isDead = true;
        entityManager.addComponent(walker, health);

        advance(10f);

        verify(audioService, never()).playSound(anyString(), anyFloat(), anyFloat());
    }

    @Test
    void anEntityWithNoVelocityComponentNeverWalks() {
        Entity entity = entityManager.createEntity();
        SoundComponent sound = new SoundComponent();
        SoundDefinition step = new SoundDefinition(STEP);
        step.minInterval = CADENCE;
        step.maxInterval = CADENCE;
        sound.actions.put(SoundComponent.Action.WALK, step);
        entityManager.addComponent(entity, sound);

        advance(10f);

        verify(audioService, never()).playSound(anyString(), anyFloat(), anyFloat());
    }
}
