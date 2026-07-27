package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.graphics.DayNightCycle;

/**
 * State of the day/night cycle for the current map, carried by the environment entity.
 *
 * <p>{@link pl.shooter.engine.ecs.systems.TimeOfDaySystem} advances {@link #time} and pushes the
 * resulting ambient colour to the light system; this component only holds the state.
 */
public class TimeOfDayComponent implements Component {

    /** Time of day normalized to {@code [0..1)}: 0.0 = midnight, 0.5 = noon. */
    public float time;

    /** Real seconds of a full in-game day. A non-positive value freezes the clock. */
    public float dayLengthSeconds = 600f;

    /** When true the clock stops but the current ambient colour is still applied. */
    public boolean paused = false;

    /** Colour gradient the time of day is sampled against; built from the map configuration. */
    public DayNightCycle cycle = new DayNightCycle(java.util.List.of());

    public TimeOfDayComponent() {
    }

    public TimeOfDayComponent(float startTime, float dayLengthSeconds, DayNightCycle cycle) {
        this.time = DayNightCycle.wrap(startTime);
        this.dayLengthSeconds = dayLengthSeconds;
        this.cycle = cycle;
    }
}
