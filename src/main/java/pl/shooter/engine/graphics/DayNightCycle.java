package pl.shooter.engine.graphics;

import pl.shooter.engine.world.MapMetadata;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The clock and the colour gradient of a day/night cycle: it advances the time of day and samples
 * the ambient multiplier for it.
 *
 * <p>Keyframes are cyclic — the last one interpolates back into the first one across midnight, so
 * a cycle never jumps. Sampling writes into a caller-owned array, because the renderer asks for a
 * value every frame and allocating there would allocate in the render loop.
 *
 * <p>Deliberately free of any graphics state so the whole cycle can be unit-tested without an
 * OpenGL context.
 */
public final class DayNightCycle {

    /** Number of floats one sample writes: red, green, blue, brightness. */
    public static final int SAMPLE_SIZE = 4;

    private final float[] times;
    /** Flattened multipliers, {@link #SAMPLE_SIZE} per keyframe — avoids per-sample indirection. */
    private final float[] values;

    public DayNightCycle(List<AmbientKeyframe> keyframes) {
        List<AmbientKeyframe> sorted = new ArrayList<>(keyframes == null ? List.of() : keyframes);
        sorted.removeIf(java.util.Objects::isNull);
        sorted.sort(Comparator.comparingDouble(AmbientKeyframe::time));

        this.times = new float[sorted.size()];
        this.values = new float[sorted.size() * SAMPLE_SIZE];
        for (int i = 0; i < sorted.size(); i++) {
            AmbientKeyframe frame = sorted.get(i);
            times[i] = wrap(frame.time());
            values[i * SAMPLE_SIZE] = frame.r();
            values[i * SAMPLE_SIZE + 1] = frame.g();
            values[i * SAMPLE_SIZE + 2] = frame.b();
            values[i * SAMPLE_SIZE + 3] = frame.brightness();
        }
    }

    /** Builds a cycle from the {@code render.dayNight.keyframes} section of a map config. */
    public static DayNightCycle fromConfig(List<MapMetadata.RenderSettings.DayNight.Keyframe> keyframes) {
        List<AmbientKeyframe> frames = new ArrayList<>();
        if (keyframes != null) {
            for (MapMetadata.RenderSettings.DayNight.Keyframe frame : keyframes) {
                if (frame == null) continue;
                frames.add(new AmbientKeyframe(frame.time, frame.r, frame.g, frame.b, frame.brightness));
            }
        }
        return new DayNightCycle(frames);
    }

    /** A cycle without keyframes has nothing to interpolate and should not be wired up at all. */
    public boolean isEmpty() {
        return times.length == 0;
    }

    public int size() {
        return times.length;
    }

    /**
     * Writes the ambient multiplier for {@code time} into {@code out} as
     * {@code [red, green, blue, brightness]}.
     *
     * <p>An empty cycle writes neutral multipliers, so a caller that skipped the emptiness check
     * still gets the map's unmodified ambient rather than a black screen.
     *
     * @param time normalized time of day; values outside {@code [0..1)} are wrapped
     * @param out  array of at least {@link #SAMPLE_SIZE} floats, owned and reused by the caller
     */
    public void sample(float time, float[] out) {
        if (out == null || out.length < SAMPLE_SIZE) {
            throw new IllegalArgumentException("sample target must hold at least " + SAMPLE_SIZE + " floats");
        }
        if (isEmpty()) {
            out[0] = 1f;
            out[1] = 1f;
            out[2] = 1f;
            out[3] = 1f;
            return;
        }
        if (times.length == 1) {
            copy(0, out);
            return;
        }

        float t = wrap(time);

        // Index of the last keyframe at or before t; -1 when t precedes the first one, which means
        // we are inside the wrap-around segment between the last and the first keyframe.
        int before = -1;
        for (int i = 0; i < times.length; i++) {
            if (times[i] <= t) before = i;
            else break;
        }

        int from;
        int to;
        float span;
        float progress;
        if (before < 0 || before == times.length - 1) {
            from = times.length - 1;
            to = 0;
            span = 1f - times[from] + times[to];
            progress = before < 0 ? 1f - times[from] + t : t - times[from];
        } else {
            from = before;
            to = before + 1;
            span = times[to] - times[from];
            progress = t - times[from];
        }

        // Two keyframes at the same time collapse the segment; take the later one instead of
        // dividing by zero.
        float alpha = span <= 0f ? 1f : progress / span;
        lerp(from, to, alpha, out);
    }

    /**
     * Moves the time of day forward by {@code deltaSeconds}, wrapping past midnight.
     *
     * @param dayLengthSeconds real seconds of a full day; a non-positive value freezes the clock
     */
    public static float advance(float time, float deltaSeconds, float dayLengthSeconds) {
        if (dayLengthSeconds <= 0f) return wrap(time);
        return wrap(time + deltaSeconds / dayLengthSeconds);
    }

    /** Normalizes any time value into {@code [0..1)}. */
    public static float wrap(float time) {
        if (!Float.isFinite(time)) return 0f;
        float wrapped = time % 1f;
        return wrapped < 0f ? wrapped + 1f : wrapped;
    }

    private void copy(int frame, float[] out) {
        int base = frame * SAMPLE_SIZE;
        out[0] = values[base];
        out[1] = values[base + 1];
        out[2] = values[base + 2];
        out[3] = values[base + 3];
    }

    private void lerp(int from, int to, float alpha, float[] out) {
        int a = from * SAMPLE_SIZE;
        int b = to * SAMPLE_SIZE;
        for (int i = 0; i < SAMPLE_SIZE; i++) {
            out[i] = values[a + i] + (values[b + i] - values[a + i]) * alpha;
        }
    }
}
