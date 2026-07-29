package pl.shooter.engine.ecs.components;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers variant selection. The assertions are about properties rather than exact sequences, because
 * the choice is random by design — pinning a sequence would only test the seed.
 */
class SoundDefinitionTest {

    private static final String A = "assets/audio/a.wav";
    private static final String B = "assets/audio/b.wav";
    private static final String C = "assets/audio/c.wav";

    @Test
    void aSingleRecordingIsAlwaysReturned() {
        SoundDefinition definition = new SoundDefinition(A);

        for (int i = 0; i < 10; i++) {
            assertEquals(A, definition.pick());
        }
    }

    @Test
    void noRecordingMeansNothingToPlay() {
        assertNull(new SoundDefinition().pick());
    }

    @Test
    void neverPicksTheSameVariantTwiceInARow() {
        // The whole point of variants: plain randomness repeats often enough to be heard, which is
        // the machine-gun effect they exist to remove.
        SoundDefinition definition = new SoundDefinition(A, B, C);

        String previous = definition.pick();
        for (int i = 0; i < 500; i++) {
            String current = definition.pick();
            assertNotEquals(previous, current, "variant repeated back to back on draw " + i);
            previous = current;
        }
    }

    @Test
    void everyVariantEventuallyGetsPlayed() {
        SoundDefinition definition = new SoundDefinition(A, B, C);

        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            seen.add(definition.pick());
        }

        assertEquals(Set.of(A, B, C), seen, "some variant is never chosen");
    }

    @Test
    void twoVariantsAlternate() {
        // With two recordings, "not the previous one" leaves exactly one choice.
        SoundDefinition definition = new SoundDefinition(A, B);

        String first = definition.pick();
        assertEquals(first.equals(A) ? B : A, definition.pick());
        assertEquals(first, definition.pick());
    }

    @Test
    void noVariationKeepsTheRecordedPitch() {
        // The default has to leave playback untouched, or declaring nothing would change behaviour.
        SoundDefinition definition = new SoundDefinition(A);

        for (int i = 0; i < 20; i++) {
            assertEquals(1f, definition.rollPitch(), 0f);
        }
    }

    @Test
    void pitchStaysInsideTheDeclaredRange() {
        SoundDefinition definition = new SoundDefinition(A);
        definition.pitchVariation = 0.08f;

        for (int i = 0; i < 500; i++) {
            float pitch = definition.rollPitch();
            assertTrue(pitch >= 0.92f && pitch <= 1.08f, "pitch out of range: " + pitch);
        }
    }

    @Test
    void pitchActuallyVariesBetweenPlays() {
        // A constant would satisfy the range check while doing nothing for the machine-gun effect.
        SoundDefinition definition = new SoundDefinition(A);
        definition.pitchVariation = 0.08f;

        Set<Float> drawn = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            drawn.add(definition.rollPitch());
        }

        assertTrue(drawn.size() > 1, "rollPitch returned the same value every time");
    }

    @Test
    void variationAppliesToASingleRecordingToo() {
        // This is why pitch complements variants instead of competing with them: with one file the
        // path never changes, yet successive plays are no longer identical.
        SoundDefinition definition = new SoundDefinition(A);
        definition.pitchVariation = 0.05f;

        Set<Float> pitches = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            assertEquals(A, definition.pick(), "a single recording must always be the one chosen");
            pitches.add(definition.rollPitch());
        }

        assertTrue(pitches.size() > 1, "one recording plus variation still produced identical plays");
    }

    @Test
    void bothLimitsOffMeansEveryAttemptPlays() {
        // The default has to be transparent, or declaring only paths would start dropping sounds.
        SoundDefinition definition = new SoundDefinition(A);

        for (int i = 0; i < 100; i++) {
            assertTrue(definition.shouldPlay(i * 0.01f), "a default definition suppressed attempt " + i);
        }
    }

    @Test
    void chanceSuppressesRoughlyItsShareOfAttempts() {
        SoundDefinition definition = new SoundDefinition(A);
        definition.chance = 0.5f;

        int played = 0;
        for (int i = 0; i < 4000; i++) {
            if (definition.shouldPlay(i)) played++;
        }

        // Wide bounds on purpose: this asserts the parameter is applied, not that the RNG is uniform.
        assertTrue(played > 1600 && played < 2400, "played " + played + " of 4000 attempts at chance 0.5");
    }

    @Test
    void minIntervalDropsAttemptsThatComeTooSoon() {
        SoundDefinition definition = new SoundDefinition(A);
        definition.minInterval = 0.5f;

        assertTrue(definition.shouldPlay(10.0f), "the first attempt has no previous play to be too close to");
        assertFalse(definition.shouldPlay(10.1f));
        assertFalse(definition.shouldPlay(10.49f));
        assertTrue(definition.shouldPlay(10.5f), "an attempt exactly one interval later is far enough apart");
    }

    @Test
    void theIntervalRunsFromTheLastSoundHeardNotTheLastAttempt() {
        // What "at most one every N seconds" means to whoever set the number: a suppressed attempt is
        // not a play, so it must not push the next allowed one further away.
        SoundDefinition definition = new SoundDefinition(A);
        definition.minInterval = 1.0f;

        assertTrue(definition.shouldPlay(0f));
        assertFalse(definition.shouldPlay(0.9f));
        assertTrue(definition.shouldPlay(1.0f), "the blocked attempt at 0.9 restarted the interval");
    }

    @Test
    void aFailedChanceRollDoesNotStartTheInterval() {
        // Same rule from the other side: nothing was heard, so nothing is being spaced out from.
        SoundDefinition definition = new SoundDefinition(A);
        definition.chance = 0.0001f;
        definition.minInterval = 100f;

        int played = 0;
        for (int i = 0; i < 200; i++) {
            if (definition.shouldPlay(0f)) played++;
        }

        // With the clock frozen, a roll that recorded the time would lock out all 199 later attempts.
        assertTrue(played < 5, "expected the chance roll to reject nearly everything, got " + played);
    }

    @Test
    void theIntervalLetsThroughExactlyItsShareOfASteadyStream() {
        SoundDefinition definition = new SoundDefinition(A);
        definition.minInterval = 1.0f;

        int played = 0;
        for (int i = 0; i < 100; i++) {
            // 0.25 and 1.0 are exact in binary, so the count is not at the mercy of rounding: a step of
            // 0.05 accumulates enough error to land a few attempts a hair under the interval.
            if (definition.shouldPlay(i * 0.25f)) played++;
        }

        // 100 attempts over 25 s, one allowed per second.
        assertEquals(25, played);
    }

    @Test
    void anEventDrivenDefinitionIsNeverDue() {
        // isDue is polled for every definition, so declaring no maxInterval has to mean "never".
        SoundDefinition definition = new SoundDefinition(A);
        definition.minInterval = 1.0f;

        for (int i = 0; i < 100; i++) {
            assertFalse(definition.isDue(i), "an event-driven definition scheduled itself");
        }
    }

    @Test
    void aScheduledDefinitionStaysQuietOnItsFirstCheck() {
        // Otherwise a creature vocalises the instant it spawns, and a group spawning together
        // vocalises in unison.
        SoundDefinition definition = new SoundDefinition(A);
        definition.minInterval = 1.0f;
        definition.maxInterval = 2.0f;

        assertFalse(definition.isDue(0f), "played immediately on spawn instead of waiting");
    }

    @Test
    void aScheduledDefinitionComesDueInsideItsWindow() {
        SoundDefinition definition = new SoundDefinition(A);
        definition.minInterval = 1.0f;
        definition.maxInterval = 2.0f;

        definition.isDue(0f); // draws the first wait

        assertFalse(definition.isDue(0.99f), "came due before the shortest declared wait");
        boolean playedByTheEnd = false;
        for (float t = 1.0f; t <= 2.0f; t += 0.05f) {
            if (definition.isDue(t)) {
                playedByTheEnd = true;
                break;
            }
        }
        assertTrue(playedByTheEnd, "never came due within the declared window");
    }

    @Test
    void successiveWaitsAreNotAllTheSameLength() {
        // A fixed cadence is what the randomised interval exists to avoid: twenty creatures on a
        // fixed timer drift into lockstep and read as one source.
        SoundDefinition definition = new SoundDefinition(A);
        definition.minInterval = 1.0f;
        definition.maxInterval = 5.0f;

        Set<Integer> gaps = new HashSet<>();
        float last = 0f;
        definition.isDue(0f);
        for (float t = 0f; t < 400f; t += 0.05f) {
            if (definition.isDue(t)) {
                gaps.add(Math.round((t - last) * 10));
                last = t;
            }
        }

        assertTrue(gaps.size() > 3, "waits barely varied: " + gaps);
    }

    @Test
    void chanceThinsOutScheduledPlaysWithoutDelayingThem() {
        // A failed roll must not postpone the next opportunity — otherwise chance and the interval
        // would compound into a much longer silence than either value suggests.
        SoundDefinition rarely = new SoundDefinition(A);
        rarely.minInterval = 1.0f;
        rarely.maxInterval = 1.0f;
        rarely.chance = 0.25f;

        SoundDefinition always = new SoundDefinition(A);
        always.minInterval = 1.0f;
        always.maxInterval = 1.0f;

        int rare = 0;
        int certain = 0;
        rarely.isDue(0f);
        always.isDue(0f);
        for (float t = 0f; t < 200f; t += 0.25f) {
            if (rarely.isDue(t)) rare++;
            if (always.isDue(t)) certain++;
        }

        assertTrue(certain > 150, "the unconditional definition should fire on every slot, got " + certain);
        assertTrue(rare > 0 && rare < certain * 0.6f,
                "chance 0.25 should thin the slots out, got " + rare + " of " + certain);
    }

    @Test
    void aReversedWindowStillProducesWaitsInsideIt() {
        // minInterval above maxInterval is a config mistake; it must not produce a negative wait,
        // which would make the sound due on every single poll.
        SoundDefinition definition = new SoundDefinition(A);
        definition.minInterval = 9.0f;
        definition.maxInterval = 2.0f;

        definition.isDue(0f);

        int played = 0;
        for (float t = 0f; t < 10f; t += 0.05f) {
            if (definition.isDue(t)) played++;
        }

        assertTrue(played <= 5, "a reversed window fired " + played + " times in 10 s");
    }

    @Test
    void aFasterRateShortensTheWait() {
        // The point of speed scaling: footsteps have to follow the legs, or sneaking and sprinting sound
        // identical — which is the objection that kept WALK out of the earlier cadence work.
        SoundDefinition slow = new SoundDefinition(A);
        slow.minInterval = 1.0f;
        slow.maxInterval = 1.0f;

        SoundDefinition fast = new SoundDefinition(A);
        fast.minInterval = 1.0f;
        fast.maxInterval = 1.0f;

        int slowPlays = 0;
        int fastPlays = 0;
        slow.isDue(0f, 1f);
        fast.isDue(0f, 2f);
        for (float t = 0f; t < 40f; t += 0.25f) {
            if (slow.isDue(t, 1f)) slowPlays++;
            if (fast.isDue(t, 2f)) fastPlays++;
        }

        assertTrue(fastPlays > slowPlays * 1.5f,
                "rate 2 should roughly double the step count, got " + fastPlays + " against " + slowPlays);
    }

    @Test
    void rateOneIsTheDeclaredInterval() {
        // So the declared numbers mean the cadence at normal speed, with nothing to compensate for.
        SoundDefinition definition = new SoundDefinition(A);
        definition.minInterval = 1.0f;
        definition.maxInterval = 1.0f;

        int played = 0;
        definition.isDue(0f, 1f);  // first check only draws the wait, by design
        for (float t = 0f; t < 25f; t += 0.25f) {
            if (definition.isDue(t, 1f)) played++;
        }

        // 24, not 25: the poll above consumed t=0 drawing the first wait, so the plays land at
        // t=1..24 and the last poll is at 24.75. The silent first check is what stops a creature
        // stepping the instant it spawns.
        assertEquals(24, played);
    }

    @Test
    void anExtremeRateCannotTurnTheCadenceIntoABuzz() {
        // A knockback spike can push velocity far above baseSpeed for a frame or two. Without a clamp
        // that would divide the wait to almost nothing and fire on every poll.
        SoundDefinition definition = new SoundDefinition(A);
        definition.minInterval = 1.0f;
        definition.maxInterval = 1.0f;

        int played = 0;
        definition.isDue(0f, 500f);
        for (float t = 0f; t < 10f; t += 0.05f) {
            if (definition.isDue(t, 500f)) played++;
        }

        // Clamped at rate 3, so at most ~30 in ten seconds rather than one per poll (200).
        assertTrue(played <= 35, "an extreme rate produced " + played + " plays in 10 s");
    }

    @Test
    void aCrawlingRateCannotSilenceTheSoundForMinutes() {
        SoundDefinition definition = new SoundDefinition(A);
        definition.minInterval = 1.0f;
        definition.maxInterval = 1.0f;

        int played = 0;
        definition.isDue(0f, 0.001f);
        for (float t = 0f; t < 30f; t += 0.25f) {
            if (definition.isDue(t, 0.001f)) played++;
        }

        // Clamped at rate 0.25, so a 4 s cadence: roughly seven plays, not zero.
        assertTrue(played >= 5, "a crawling rate produced only " + played + " plays in 30 s");
    }

    @Test
    void separateDefinitionsKeepSeparateIntervals() {
        // Components are rebuilt per entity, so one zombie's grunt must not silence another's.
        SoundDefinition first = new SoundDefinition(A);
        SoundDefinition second = new SoundDefinition(A);
        first.minInterval = 1.0f;
        second.minInterval = 1.0f;

        assertTrue(first.shouldPlay(0f));
        assertTrue(second.shouldPlay(0f), "the second entity was blocked by the first entity's play");
    }

    @Test
    void separateDefinitionsKeepSeparateHistories() {
        // Components are rebuilt per entity, so two units must not share a last-played variant —
        // otherwise one zombie's grunt would constrain another's.
        SoundDefinition first = new SoundDefinition(A, B);
        SoundDefinition second = new SoundDefinition(A, B);

        first.pick();
        first.pick();
        // second has no history yet, so either variant is allowed on its first draw
        assertTrue(List.of(A, B).contains(second.pick()));
    }
}
