package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.assets.AudioService;
import pl.shooter.engine.assets.WavDuration;
import pl.shooter.engine.config.models.AudioConfig;
import pl.shooter.engine.config.models.PlayerConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.SoundComponent;
import pl.shooter.engine.ecs.components.SoundDefinition;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.HitEvent;

import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Covers {@code maxConcurrent} — the one sound limit that is not per entity.
 * <p>
 * The distinction is the whole reason it exists: {@code minInterval} stops one creature repeating
 * itself, but twenty creatures each allowed two moans is forty moans. So the budget has to be shared
 * across entities, and these tests are mostly about that sharing being real.
 */
class SoundConcurrencyTest {

    private static final String GRUNT_A = "assets/audio/a.wav";
    private static final String GRUNT_B = "assets/audio/b.wav";
    private static final String OTHER_CREATURE = "assets/audio/other.wav";

    /** Every clip is one second long, so the arithmetic in the tests stays obvious. */
    private static final float CLIP = 1.0f;

    private Files originalFiles;
    private EntityManager entityManager;
    private EventBus eventBus;
    private AudioService audioService;
    private SoundSystem system;

    @BeforeEach
    void setUp() {
        // SoundSystem checks Gdx.files.internal(path).exists() before playing. Gdx.files is a plain
        // static field, so a stub is enough — no headless backend needed.
        originalFiles = Gdx.files;
        FileHandle handle = mock(FileHandle.class);
        when(handle.exists()).thenReturn(true);
        Files files = mock(Files.class);
        when(files.internal(anyString())).thenReturn(handle);
        Gdx.files = files;

        entityManager = new EntityManager();
        eventBus = new EventBus();
        audioService = mock(AudioService.class);
        when(audioService.getDuration(anyString())).thenReturn(CLIP);

        system = new SoundSystem(entityManager, eventBus, audioService, mock(AssetService.class), new PlayerConfig(), new AudioConfig());
    }

    @AfterEach
    void tearDown() {
        Gdx.files = originalFiles;  // static global: leaving a mock behind would poison other tests
    }

    /** A creature whose HIT sound is declared exactly as given. */
    private Entity creature(int maxConcurrent, String... paths) {
        Entity entity = entityManager.createEntity();
        SoundComponent sound = new SoundComponent();
        SoundDefinition definition = new SoundDefinition(paths);
        definition.maxConcurrent = maxConcurrent;
        sound.actions.put(SoundComponent.Action.HIT, definition);
        entityManager.addComponent(entity, sound);
        return entity;
    }

    private void hit(Entity victim) {
        eventBus.publish(new HitEvent(victim, -1, 1, "test"));
    }

    private void advance(float seconds) {
        for (float elapsed = 0; elapsed < seconds; elapsed += 0.1f) {
            system.update(0.1f);
        }
    }

    private void verifyPlayed(int times) {
        verify(audioService, times(times)).playSound(anyString(), anyFloat(), anyFloat());
    }

    @Test
    void oneEntityIsNotLimitedBelowTheBudget() {
        Entity zombie = creature(2, GRUNT_A);

        hit(zombie);

        verifyPlayed(1);
    }

    @Test
    void separateEntitiesShareOneBudget() {
        // The point of the whole feature. Three creatures, budget of two, all hit at once.
        Entity first = creature(2, GRUNT_A);
        Entity second = creature(2, GRUNT_A);
        Entity third = creature(2, GRUNT_A);

        hit(first);
        hit(second);
        hit(third);

        verifyPlayed(2);
    }

    @Test
    void aSlotFreesUpOnceTheClipHasFinished() {
        Entity first = creature(1, GRUNT_A);
        Entity second = creature(1, GRUNT_A);

        hit(first);
        hit(second);
        verifyPlayed(1);

        advance(CLIP + 0.2f);
        hit(second);

        verifyPlayed(2);
    }

    @Test
    void theSlotIsStillHeldWhileTheClipIsPlaying() {
        Entity first = creature(1, GRUNT_A);
        Entity second = creature(1, GRUNT_A);

        hit(first);
        advance(CLIP / 2);
        hit(second);

        verifyPlayed(1);
    }

    @Test
    void variantsOfOneActionShareTheBudget() {
        // Otherwise declaring three recordings would silently triple the limit — which is the opposite
        // of what a limit is for.
        Entity first = creature(1, GRUNT_A, GRUNT_B);
        Entity second = creature(1, GRUNT_A, GRUNT_B);

        hit(first);
        hit(second);

        verifyPlayed(1);
    }

    @Test
    void differentCreaturesKeepSeparateBudgets() {
        // Same action, different recordings: a zombie's budget must not silence a spider.
        Entity zombie = creature(1, GRUNT_A);
        Entity spider = creature(1, OTHER_CREATURE);

        hit(zombie);
        hit(spider);

        verifyPlayed(2);
    }

    @Test
    void noBudgetMeansNoLimit() {
        // Zero is the default, so declaring nothing must not start dropping sounds.
        Entity first = creature(0, GRUNT_A);
        Entity second = creature(0, GRUNT_A);
        Entity third = creature(0, GRUNT_A);

        hit(first);
        hit(second);
        hit(third);

        verifyPlayed(3);
    }

    @Test
    void anUnmeasurableClipIsNotLimited() {
        // A duration we cannot read (anything but WAV) would have to be guessed, and a guess either
        // frees the slot early or holds it forever. Leaving the action unlimited is the honest choice.
        //
        // What this test does NOT pin down: it passes with or without the explicit UNKNOWN guard in
        // SoundSystem.recordPlay. Booking a duration of -1 yields an end time already in the past,
        // which the next prune discards, so the budget is never consumed either way — the two versions
        // are behaviour-equivalent and no test can separate them. Verified by mutation, not assumed.
        // The guard therefore earns its place by avoiding a pointless allocation and by logging the
        // reason, not by making this assertion pass. Do not read a green run here as proof it is there.
        when(audioService.getDuration(anyString())).thenReturn(WavDuration.UNKNOWN);
        Entity first = creature(1, GRUNT_A);
        Entity second = creature(1, GRUNT_A);

        hit(first);
        hit(second);

        verifyPlayed(2);
    }

    @Test
    void beingBlockedDoesNotConsumeTheEntitysOwnInterval() {
        // The limit is checked before the cadence gate on purpose: if a rejected play still stamped
        // minInterval, a creature silenced by a crowd would then be silenced again by its own floor.
        Entity loud = creature(1, GRUNT_A);
        Entity blocked = creature(1, GRUNT_A);
        entityManager.getComponent(blocked, SoundComponent.class)
                .definition(SoundComponent.Action.HIT).minInterval = 5.0f;

        hit(loud);
        hit(blocked);          // rejected by the scene budget
        verifyPlayed(1);

        advance(CLIP + 0.2f);  // the budget frees, but only 1.2 s of the 5 s floor has passed
        hit(blocked);

        verifyPlayed(2);
    }

    @Test
    void theBudgetIsPerActionNotSharedAcrossActions() {
        Entity zombie = creature(1, GRUNT_A);
        SoundDefinition death = new SoundDefinition(GRUNT_A);
        death.maxConcurrent = 1;
        entityManager.getComponent(zombie, SoundComponent.class)
                .actions.put(SoundComponent.Action.DEATH, death);

        hit(zombie);
        eventBus.publish(new pl.shooter.engine.events.DeathEvent(zombie, -1));

        // A hit filling the HIT budget must not stop the death sound, even from the same recording.
        verifyPlayed(2);
    }
}
