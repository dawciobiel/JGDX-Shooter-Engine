package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.WeatherComponent;
import pl.shooter.engine.graphics.FogOverlay;
import pl.shooter.engine.graphics.WeatherField;
import pl.shooter.engine.graphics.WeatherParticleLayer;
import pl.shooter.engine.graphics.WeatherType;

/**
 * Simulates the weather declared by the current map: advances the precipitation field and keeps the
 * fog overlay in sync with the {@link WeatherComponent} on the environment entity.
 *
 * <p>Only simulation lives here; drawing belongs to {@link WeatherParticleLayer} and
 * {@link FogOverlay}, which {@code RenderSystem} owns. That split is deliberate — being a registered
 * engine system means freezing the world (help overlay, end-of-map summary, dialogue) also freezes
 * the rain, instead of leaving it falling behind a paused panel.
 *
 * <p>The environment entity is handed in rather than queried every frame: a component query
 * allocates a list, and this runs once per frame.
 */
public class WeatherSystem extends GameSystem {

    private final Entity environment;
    private final WeatherField field;
    private final WeatherParticleLayer particleLayer;
    private final FogOverlay fog;

    /** Optional — weather stays silent when no ambience system is attached. */
    private AmbientSoundSystem ambientSound;
    /** Last request handed to the ambience system, so an unchanged loop is not re-requested. */
    private String requestedLoop = null;
    private float requestedVolume = 0f;

    public WeatherSystem(EntityManager entityManager, Entity environment, int maxParticles) {
        super(entityManager);
        this.environment = environment;
        this.field = new WeatherField(maxParticles);
        this.particleLayer = new WeatherParticleLayer(field);
        this.fog = new FogOverlay();
    }

    @Override
    public void update(float deltaTime) {
        WeatherComponent weather = entityManager.getComponent(environment, WeatherComponent.class);
        if (weather == null) {
            field.update(deltaTime, WeatherType.NONE, 0f, 0f, 0f);
            fog.set(0f, 0f, 0f, 0f);
            applyAudio(null, 0f);
            return;
        }

        field.update(deltaTime, weather.type, weather.intensity, weather.windX, weather.windY);
        particleLayer.setWind(weather.windX);

        if (weather.type == WeatherType.FOG) {
            fog.set(weather.fogR, weather.fogG, weather.fogB, weather.fogDensity * clamp01(weather.intensity));
        } else {
            fog.set(weather.fogR, weather.fogG, weather.fogB, 0f);
        }

        // Silence covers both "no weather" and "no sound configured", so a map can have visuals
        // without audio and vice versa.
        boolean audible = weather.type != WeatherType.NONE && weather.audioLoop != null;
        applyAudio(audible ? weather.audioLoop : null, volumeFor(weather.audioVolume, weather.intensity));
    }

    /** Loop volume for a given intensity: silent at zero, the configured volume at full. */
    static float volumeFor(float configuredVolume, float intensity) {
        return clamp01(configuredVolume) * clamp01(intensity);
    }

    /**
     * Forwards the requested loop to the ambience system, but only when it actually changed —
     * otherwise every frame would re-request the same sound.
     */
    private void applyAudio(String loop, float volume) {
        if (ambientSound == null) return;

        boolean sameLoop = loop == null ? requestedLoop == null : loop.equals(requestedLoop);
        if (sameLoop && Math.abs(volume - requestedVolume) < 0.01f) return;

        requestedLoop = loop;
        requestedVolume = volume;
        ambientSound.setWeatherLoop(loop, volume);
    }

    private static float clamp01(float value) {
        if (!Float.isFinite(value)) return 0f;
        return Math.max(0f, Math.min(1f, value));
    }

    /**
     * Attaches the ambience system that plays the weather loop. Wired after construction because the
     * ambience system is created later; without it the weather is simply silent.
     */
    public void setAmbientSound(AmbientSoundSystem ambientSound) {
        this.ambientSound = ambientSound;
    }

    /** Precipitation layer, drawn inside the scene frame buffer so the lighting pass affects it. */
    public WeatherParticleLayer getParticleLayer() {
        return particleLayer;
    }

    /** Haze drawn after the lighting composite. */
    public FogOverlay getFogOverlay() {
        return fog;
    }

    @Override
    public void resize(int width, int height) {
        field.resize(width, height);
    }

    @Override
    public void dispose() {
        particleLayer.dispose();
        fog.dispose();
    }
}
