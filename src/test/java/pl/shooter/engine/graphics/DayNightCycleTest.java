package pl.shooter.engine.graphics;

import org.junit.jupiter.api.Test;
import pl.shooter.engine.world.MapMetadata;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the day/night clock and its colour gradient: keyframe interpolation, the wrap-around
 * segment across midnight, and the degenerate configurations a map can declare.
 */
class DayNightCycleTest {

    private static final float EPS = 1e-5f;

    /** Midnight dark, noon full — the two-keyframe cycle used by most assertions here. */
    private static DayNightCycle nightAndNoon() {
        return new DayNightCycle(List.of(
                new AmbientKeyframe(0.0f, 0.0f, 0.0f, 0.0f, 0.0f),
                new AmbientKeyframe(0.5f, 1.0f, 1.0f, 1.0f, 1.0f)));
    }

    private static float[] sample(DayNightCycle cycle, float time) {
        float[] out = new float[DayNightCycle.SAMPLE_SIZE];
        cycle.sample(time, out);
        return out;
    }

    @Test
    void interpolatesBetweenSurroundingKeyframes() {
        float[] out = sample(nightAndNoon(), 0.25f);

        assertArrayEquals(new float[]{0.5f, 0.5f, 0.5f, 0.5f}, out, EPS);
    }

    @Test
    void returnsKeyframeValuesExactlyAtKeyframeTimes() {
        DayNightCycle cycle = nightAndNoon();

        assertArrayEquals(new float[]{0f, 0f, 0f, 0f}, sample(cycle, 0.0f), EPS);
        assertArrayEquals(new float[]{1f, 1f, 1f, 1f}, sample(cycle, 0.5f), EPS);
    }

    @Test
    void interpolatesAcrossMidnightBackIntoTheFirstKeyframe() {
        DayNightCycle cycle = nightAndNoon();

        // Halfway through the wrap-around segment (0.5 -> 1.0/0.0) is halfway back to darkness.
        assertArrayEquals(new float[]{0.5f, 0.5f, 0.5f, 0.5f}, sample(cycle, 0.75f), EPS);
        // Just before midnight the cycle is nearly at the first keyframe, not jumping.
        assertArrayEquals(new float[]{0.02f, 0.02f, 0.02f, 0.02f}, sample(cycle, 0.99f), EPS);
    }

    @Test
    void wrapAroundSegmentAlsoCoversTimesBeforeTheFirstKeyframe() {
        // First keyframe at 0.25, so 0.0 sits inside the segment from the last one (0.75).
        DayNightCycle cycle = new DayNightCycle(List.of(
                new AmbientKeyframe(0.25f, 1f, 1f, 1f, 1f),
                new AmbientKeyframe(0.75f, 0f, 0f, 0f, 0f)));

        // 0.0 is exactly halfway from 0.75 to 0.25 (a 0.5-long segment through midnight).
        assertArrayEquals(new float[]{0.5f, 0.5f, 0.5f, 0.5f}, sample(cycle, 0.0f), EPS);
    }

    @Test
    void keyframeOrderInConfigDoesNotMatter() {
        DayNightCycle shuffled = new DayNightCycle(Arrays.asList(
                new AmbientKeyframe(0.5f, 1.0f, 1.0f, 1.0f, 1.0f),
                new AmbientKeyframe(0.0f, 0.0f, 0.0f, 0.0f, 0.0f)));

        assertArrayEquals(sample(nightAndNoon(), 0.25f), sample(shuffled, 0.25f), EPS);
    }

    @Test
    void singleKeyframeHoldsAConstantAmbient() {
        DayNightCycle cycle = new DayNightCycle(List.of(new AmbientKeyframe(0.3f, 0.4f, 0.5f, 0.6f, 0.7f)));

        assertArrayEquals(new float[]{0.4f, 0.5f, 0.6f, 0.7f}, sample(cycle, 0.0f), EPS);
        assertArrayEquals(new float[]{0.4f, 0.5f, 0.6f, 0.7f}, sample(cycle, 0.9f), EPS);
    }

    @Test
    void emptyCycleSamplesNeutralMultipliers() {
        DayNightCycle cycle = new DayNightCycle(List.of());

        assertTrue(cycle.isEmpty());
        assertArrayEquals(new float[]{1f, 1f, 1f, 1f}, sample(cycle, 0.42f), EPS);
    }

    @Test
    void nullKeyframeListAndNullEntriesAreIgnored() {
        assertTrue(new DayNightCycle(null).isEmpty());

        List<AmbientKeyframe> withHole = new ArrayList<>();
        withHole.add(null);
        withHole.add(new AmbientKeyframe(0.5f, 1f, 1f, 1f, 1f));

        assertEquals(1, new DayNightCycle(withHole).size());
    }

    @Test
    void duplicateKeyframeTimesDoNotDivideByZero() {
        DayNightCycle cycle = new DayNightCycle(List.of(
                new AmbientKeyframe(0.5f, 0f, 0f, 0f, 0f),
                new AmbientKeyframe(0.5f, 1f, 1f, 1f, 1f)));

        float[] out = sample(cycle, 0.5f);

        for (float value : out) {
            assertTrue(Float.isFinite(value), "collapsed segment must not produce NaN/Infinity");
        }
    }

    @Test
    void sampleRejectsATooSmallTarget() {
        DayNightCycle cycle = nightAndNoon();

        assertThrows(IllegalArgumentException.class, () -> cycle.sample(0.5f, new float[3]));
        assertThrows(IllegalArgumentException.class, () -> cycle.sample(0.5f, null));
    }

    @Test
    void wrapNormalizesAnyTimeIntoASingleDay() {
        assertEquals(0.25f, DayNightCycle.wrap(0.25f), EPS);
        assertEquals(0.25f, DayNightCycle.wrap(1.25f), EPS);
        assertEquals(0.75f, DayNightCycle.wrap(-0.25f), EPS);
        assertEquals(0.0f, DayNightCycle.wrap(1.0f), EPS);
        assertEquals(0.0f, DayNightCycle.wrap(Float.NaN), EPS);
    }

    @Test
    void advanceMovesTheClockProportionallyToDayLength() {
        // A tenth of a 100-second day.
        assertEquals(0.1f, DayNightCycle.advance(0.0f, 10f, 100f), EPS);
        assertEquals(0.6f, DayNightCycle.advance(0.5f, 10f, 100f), EPS);
    }

    @Test
    void advanceWrapsPastMidnight() {
        assertEquals(0.05f, DayNightCycle.advance(0.95f, 10f, 100f), EPS);
    }

    @Test
    void advanceFreezesTheClockForANonPositiveDayLength() {
        assertEquals(0.42f, DayNightCycle.advance(0.42f, 10f, 0f), EPS);
        assertEquals(0.42f, DayNightCycle.advance(0.42f, 10f, -5f), EPS);
    }

    @Test
    void builtFromMapConfigurationKeepingKeyframeValues() {
        MapMetadata.RenderSettings.DayNight config = new MapMetadata.RenderSettings.DayNight();
        MapMetadata.RenderSettings.DayNight.Keyframe midnight = new MapMetadata.RenderSettings.DayNight.Keyframe();
        midnight.time = 0f;
        midnight.r = 0.1f;
        midnight.g = 0.2f;
        midnight.b = 0.3f;
        midnight.brightness = 0.4f;
        config.keyframes.add(midnight);
        config.keyframes.add(null);

        DayNightCycle cycle = DayNightCycle.fromConfig(config.keyframes);

        assertFalse(cycle.isEmpty());
        assertEquals(1, cycle.size());
        assertArrayEquals(new float[]{0.1f, 0.2f, 0.3f, 0.4f}, sample(cycle, 0f), EPS);
    }

    @Test
    void fromConfigWithoutKeyframesIsEmpty() {
        assertTrue(DayNightCycle.fromConfig(null).isEmpty());
        assertTrue(DayNightCycle.fromConfig(List.of()).isEmpty());
    }
}
