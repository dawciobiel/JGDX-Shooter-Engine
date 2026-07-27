package pl.shooter.engine.graphics;

/**
 * Kind of weather a map declares in {@code render.weather.type}.
 *
 * <p>{@link #RAIN} and {@link #SNOW} are particle effects drawn into the scene, so the night
 * ambient darkens them like everything else. {@link #FOG} is not particles at all — it is a
 * translucent overlay applied after the lighting pass.
 */
public enum WeatherType {
    /** No weather; nothing is simulated or drawn. */
    NONE,
    /** Fast, wind-slanted streaks. */
    RAIN,
    /** Slow, swaying flakes. */
    SNOW,
    /** Flat translucent haze over the lit scene. */
    FOG
}
