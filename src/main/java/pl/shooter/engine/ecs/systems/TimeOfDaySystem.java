package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.TimeOfDayComponent;
import pl.shooter.engine.graphics.AmbientSettings;
import pl.shooter.engine.graphics.DayNightCycle;

/**
 * Advances the day/night cycle and feeds the resulting ambient colour to the {@link LightSystem}.
 *
 * <p>The sampled keyframe multiplies the map's base ambient instead of replacing it, so a map keeps
 * its own tint across the whole day.
 *
 * <p>Registered with the engine, so freezing the world (help overlay, end-of-map summary) also
 * stops the clock. The environment entity is handed in rather than queried every frame — a
 * component query allocates a list, and this runs once per frame.
 */
public class TimeOfDaySystem extends GameSystem {

    private final Entity environment;
    private final LightSystem lightSystem;
    private final AmbientSettings base;
    private final float[] sample = new float[DayNightCycle.SAMPLE_SIZE];

    public TimeOfDaySystem(EntityManager entityManager, Entity environment, LightSystem lightSystem,
                           AmbientSettings base) {
        super(entityManager);
        this.environment = environment;
        this.lightSystem = lightSystem;
        this.base = base;
    }

    @Override
    public void update(float deltaTime) {
        TimeOfDayComponent timeOfDay = entityManager.getComponent(environment, TimeOfDayComponent.class);
        if (timeOfDay == null || timeOfDay.cycle == null) return;

        if (!timeOfDay.paused) {
            timeOfDay.time = DayNightCycle.advance(timeOfDay.time, deltaTime, timeOfDay.dayLengthSeconds);
        }

        timeOfDay.cycle.sample(timeOfDay.time, sample);
        lightSystem.setAmbientColor(
            base.r() * sample[0],
            base.g() * sample[1],
            base.b() * sample[2],
            base.a(),
            base.brightness() * sample[3]
        );
    }

    /** Current time of day, normalized to {@code [0..1)} — for HUD, debug and tests. */
    public float getTimeOfDay() {
        TimeOfDayComponent timeOfDay = entityManager.getComponent(environment, TimeOfDayComponent.class);
        return timeOfDay == null ? 0f : timeOfDay.time;
    }
}
