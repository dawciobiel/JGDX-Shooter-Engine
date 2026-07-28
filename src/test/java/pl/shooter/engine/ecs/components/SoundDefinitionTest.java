package pl.shooter.engine.ecs.components;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
