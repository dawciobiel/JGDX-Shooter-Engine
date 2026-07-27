package pl.shooter.engine.ecs.systems;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Covers {@link WeatherSystem#volumeFor(float, float)} — the loop follows the weather intensity, so a
 * drizzle is quiet and a downpour is at the configured volume.
 */
class WeatherSystemVolumeTest {

    private static final float EPS = 1e-6f;

    @Test
    void fullIntensityPlaysAtTheConfiguredVolume() {
        assertEquals(0.6f, WeatherSystem.volumeFor(0.6f, 1f), EPS);
    }

    @Test
    void volumeScalesWithIntensity() {
        assertEquals(0.3f, WeatherSystem.volumeFor(0.6f, 0.5f), EPS);
        assertEquals(0.15f, WeatherSystem.volumeFor(0.6f, 0.25f), EPS);
    }

    @Test
    void zeroIntensityIsSilent() {
        assertEquals(0f, WeatherSystem.volumeFor(0.6f, 0f), EPS);
    }

    @Test
    void outOfRangeValuesAreClamped() {
        assertEquals(1f, WeatherSystem.volumeFor(2f, 3f), EPS, "volume cannot exceed full scale");
        assertEquals(0f, WeatherSystem.volumeFor(-1f, 1f), EPS);
        assertEquals(0f, WeatherSystem.volumeFor(0.6f, -1f), EPS);
        assertEquals(0f, WeatherSystem.volumeFor(Float.NaN, 1f), EPS);
        assertEquals(0f, WeatherSystem.volumeFor(0.6f, Float.NaN), EPS);
    }
}
