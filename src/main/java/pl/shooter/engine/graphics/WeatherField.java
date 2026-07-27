package pl.shooter.engine.graphics;

import com.badlogic.gdx.math.MathUtils;

/**
 * Simulation of a screen-space precipitation field: a fixed pool of particles that fall, drift with
 * the wind and wrap around the viewport edges.
 *
 * <p>Deliberately pool-based rather than one ECS entity per drop. A storm is thousands of particles
 * per frame; entity churn and a per-drop component lookup would cost far more than the drawing.
 * Nothing is ever created or removed here — a particle that leaves the screen is repositioned, so a
 * running simulation allocates nothing.
 *
 * <p>Free of any graphics state so it can be unit-tested; {@link WeatherParticleLayer} draws it.
 */
public final class WeatherField {

    /** Vertical travel beyond the viewport before a particle is recycled, in pixels. */
    private static final float MARGIN = 64f;

    private final float[] x;
    private final float[] y;
    /** Per-particle speed multiplier, so a burst of rain does not look like a solid comb. */
    private final float[] speedScale;
    /** Per-particle phase for the swaying motion of snow. */
    private final float[] phase;

    private int width = 1;
    private int height = 1;
    private WeatherType type = WeatherType.NONE;
    private int activeCount = 0;

    public WeatherField(int maxParticles) {
        int capacity = Math.max(0, maxParticles);
        this.x = new float[capacity];
        this.y = new float[capacity];
        this.speedScale = new float[capacity];
        this.phase = new float[capacity];
        for (int i = 0; i < capacity; i++) {
            speedScale[i] = MathUtils.random(0.75f, 1.25f);
            phase[i] = MathUtils.random(0f, MathUtils.PI2);
        }
    }

    /** Viewport the field spans; particles wrap inside it. */
    public void resize(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        scatterAll();
    }

    public int capacity() {
        return x.length;
    }

    public int activeCount() {
        return activeCount;
    }

    public WeatherType type() {
        return type;
    }

    public float x(int index) {
        return x[index];
    }

    public float y(int index) {
        return y[index];
    }

    /**
     * Number of particles a given intensity activates. Intensity is clamped to {@code [0..1]}, so a
     * map cannot ask for more than the pool holds.
     */
    public int particlesFor(float intensity) {
        if (!Float.isFinite(intensity) || intensity <= 0f) return 0;
        return Math.round(Math.min(1f, intensity) * capacity());
    }

    /**
     * Advances the simulation.
     *
     * @param type      current weather; {@link WeatherType#RAIN} and {@link WeatherType#SNOW} are
     *                  simulated, anything else deactivates the field
     * @param intensity {@code [0..1]}, scales how many particles of the pool are active
     * @param windX     horizontal wind in pixels per second
     * @param windY     vertical wind in pixels per second, added to the fall speed
     */
    public void update(float deltaTime, WeatherType type, float intensity, float windX, float windY) {
        boolean precipitation = type == WeatherType.RAIN || type == WeatherType.SNOW;
        if (!precipitation || capacity() == 0) {
            this.type = type == null ? WeatherType.NONE : type;
            this.activeCount = 0;
            return;
        }

        // Growing the active slice must not show a wall of particles marching in from the top edge,
        // so freshly activated ones are scattered over the whole viewport.
        int wanted = particlesFor(intensity);
        if (wanted > activeCount) {
            for (int i = activeCount; i < wanted; i++) scatter(i);
        }
        this.type = type;
        this.activeCount = wanted;

        float fallSpeed = type == WeatherType.RAIN ? 900f : 110f;
        float sway = type == WeatherType.SNOW ? 26f : 0f;

        for (int i = 0; i < activeCount; i++) {
            float speed = (fallSpeed + windY) * speedScale[i];
            y[i] -= speed * deltaTime;
            x[i] += windX * deltaTime;

            if (sway > 0f) {
                phase[i] += deltaTime * 1.6f;
                x[i] += MathUtils.sin(phase[i]) * sway * deltaTime;
            }

            if (y[i] < -MARGIN) {
                // Recycle over the top edge; horizontal position is fresh so streaks do not
                // reappear in the same column every pass.
                y[i] = height + MathUtils.random(0f, MARGIN);
                x[i] = MathUtils.random(-MARGIN, width + MARGIN);
            }
            if (x[i] < -MARGIN) x[i] = width + MARGIN;
            else if (x[i] > width + MARGIN) x[i] = -MARGIN;
        }
    }

    private void scatterAll() {
        for (int i = 0; i < capacity(); i++) scatter(i);
    }

    private void scatter(int index) {
        x[index] = MathUtils.random(-MARGIN, width + MARGIN);
        y[index] = MathUtils.random(-MARGIN, height + MARGIN);
    }
}
