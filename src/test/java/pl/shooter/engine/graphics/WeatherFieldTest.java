package pl.shooter.engine.graphics;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the precipitation simulation: how intensity maps onto the particle pool, that particles
 * stay inside the wrap-around area, and the degenerate configurations a map can declare.
 */
class WeatherFieldTest {

    private static final int CAPACITY = 200;
    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    /** Same margin the field uses to recycle particles off-screen. */
    private static final float MARGIN = 64f;

    private WeatherField field;

    @BeforeEach
    void setUp() {
        field = new WeatherField(CAPACITY);
        field.resize(WIDTH, HEIGHT);
    }

    @Test
    void intensityScalesTheActivePartOfThePool() {
        assertEquals(0, field.particlesFor(0f));
        assertEquals(CAPACITY / 2, field.particlesFor(0.5f));
        assertEquals(CAPACITY, field.particlesFor(1f));
    }

    @Test
    void intensityIsClampedToThePoolSize() {
        assertEquals(CAPACITY, field.particlesFor(2.5f), "a map cannot ask for more than the pool holds");
        assertEquals(0, field.particlesFor(-1f));
        assertEquals(0, field.particlesFor(Float.NaN));
    }

    @Test
    void updateActivatesParticlesForTheCurrentIntensity() {
        field.update(0.016f, WeatherType.RAIN, 0.25f, 0f, 0f);

        assertEquals(WeatherType.RAIN, field.type());
        assertEquals(CAPACITY / 4, field.activeCount());
    }

    @Test
    void nonPrecipitationWeatherDeactivatesTheField() {
        field.update(0.016f, WeatherType.RAIN, 1f, 0f, 0f);
        assertEquals(CAPACITY, field.activeCount());

        field.update(0.016f, WeatherType.FOG, 1f, 0f, 0f);
        assertEquals(0, field.activeCount(), "fog is an overlay, not particles");

        field.update(0.016f, WeatherType.NONE, 1f, 0f, 0f);
        assertEquals(0, field.activeCount());
    }

    @Test
    void nullWeatherIsTreatedAsNone() {
        field.update(0.016f, null, 1f, 0f, 0f);

        assertEquals(WeatherType.NONE, field.type());
        assertEquals(0, field.activeCount());
    }

    @Test
    void particlesStayWithinTheWrapAreaWhileFalling() {
        field.update(0.016f, WeatherType.RAIN, 1f, 0f, 0f);

        // Several seconds of simulation: every particle must have been recycled at least once.
        for (int step = 0; step < 400; step++) {
            field.update(0.016f, WeatherType.RAIN, 1f, 0f, 0f);
        }

        for (int i = 0; i < field.activeCount(); i++) {
            assertTrue(field.y(i) >= -MARGIN && field.y(i) <= HEIGHT + MARGIN,
                    "particle " + i + " left the vertical wrap area: " + field.y(i));
            assertTrue(field.x(i) >= -MARGIN && field.x(i) <= WIDTH + MARGIN,
                    "particle " + i + " left the horizontal wrap area: " + field.x(i));
        }
    }

    @Test
    void strongWindDoesNotPushParticlesOutOfTheWrapArea() {
        for (int step = 0; step < 200; step++) {
            field.update(0.016f, WeatherType.SNOW, 1f, 1200f, 0f);
        }

        for (int i = 0; i < field.activeCount(); i++) {
            assertTrue(field.x(i) >= -MARGIN && field.x(i) <= WIDTH + MARGIN,
                    "wind carried particle " + i + " outside the wrap area: " + field.x(i));
        }
    }

    @Test
    void particlesActuallyFall() {
        field.update(0.016f, WeatherType.RAIN, 1f, 0f, 0f);

        // The topmost particle cannot be recycled by a single step, so the assertion does not
        // depend on where the pool happened to be scattered — picking an arbitrary index made this
        // test flaky, failing whenever that particle wrapped to the top edge in the same step.
        int highest = 0;
        for (int i = 1; i < field.activeCount(); i++) {
            if (field.y(i) > field.y(highest)) highest = i;
        }
        float before = field.y(highest);

        field.update(0.016f, WeatherType.RAIN, 1f, 0f, 0f);

        assertTrue(field.y(highest) < before, "rain must move downwards");
    }

    @Test
    void anEmptyPoolIsHarmless() {
        WeatherField empty = new WeatherField(0);
        empty.resize(WIDTH, HEIGHT);

        empty.update(0.016f, WeatherType.RAIN, 1f, 100f, 0f);

        assertEquals(0, empty.capacity());
        assertEquals(0, empty.activeCount());
    }

    @Test
    void negativeCapacityIsClampedInsteadOfThrowing() {
        WeatherField negative = new WeatherField(-10);

        assertEquals(0, negative.capacity());
    }

    @Test
    void resizeKeepsParticlesInsideTheNewViewport() {
        field.update(0.016f, WeatherType.RAIN, 1f, 0f, 0f);
        field.resize(320, 240);

        for (int i = 0; i < field.capacity(); i++) {
            assertTrue(field.x(i) >= -MARGIN && field.x(i) <= 320 + MARGIN, "x outside new viewport: " + field.x(i));
            assertTrue(field.y(i) >= -MARGIN && field.y(i) <= 240 + MARGIN, "y outside new viewport: " + field.y(i));
        }
    }
}
