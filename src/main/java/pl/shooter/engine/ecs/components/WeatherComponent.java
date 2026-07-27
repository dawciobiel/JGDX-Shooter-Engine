package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.graphics.WeatherType;

/**
 * Weather state of the current map, carried by the environment entity alongside
 * {@link TimeOfDayComponent}.
 *
 * <p>{@link pl.shooter.engine.ecs.systems.WeatherSystem} reads it every frame, so changing these
 * fields at runtime (a trigger zone, a scripted storm) takes effect immediately — that is why the
 * state lives here rather than inside the system.
 */
public class WeatherComponent implements Component {

    public WeatherType type = WeatherType.NONE;

    /** How heavy the weather is, {@code [0..1]}: scales particle count and fog density. */
    public float intensity = 0f;

    /** Horizontal wind in pixels per second; slants rain and pushes snow sideways. */
    public float windX = 0f;

    /** Vertical wind in pixels per second, added to the fall speed. */
    public float windY = 0f;

    /** Colour of the fog haze (used only by {@link WeatherType#FOG}). */
    public float fogR = 0.72f;
    public float fogG = 0.75f;
    public float fogB = 0.8f;

    /** Haze opacity at {@code intensity == 1}; the actual opacity scales with intensity. */
    public float fogDensity = 0.55f;

    /** Looping ambience for this weather (rain, wind); {@code null} means the weather is silent. */
    public String audioLoop = null;

    /** Loop volume at {@code intensity == 1}; the played volume scales with intensity. */
    public float audioVolume = 0.6f;

    public WeatherComponent() {
    }

    public WeatherComponent(WeatherType type, float intensity, float windX, float windY) {
        this.type = type;
        this.intensity = intensity;
        this.windX = windX;
        this.windY = windY;
    }
}
