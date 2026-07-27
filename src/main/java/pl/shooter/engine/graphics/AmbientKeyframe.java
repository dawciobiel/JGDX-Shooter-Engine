package pl.shooter.engine.graphics;

/**
 * Ambient multiplier at one point of the day.
 *
 * <p>The colour and brightness multiply the map's base ambient rather than replacing it, so a map
 * keeps its own tint (a red Mars, a cold bunker) through the whole cycle.
 *
 * @param time       point of the day, normalized to {@code [0..1)}: 0.0 = midnight, 0.5 = noon
 * @param r          red multiplier
 * @param g          green multiplier
 * @param b          blue multiplier
 * @param brightness brightness multiplier
 */
public record AmbientKeyframe(float time, float r, float g, float b, float brightness) {
}
