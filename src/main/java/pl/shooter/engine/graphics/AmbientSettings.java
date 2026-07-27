package pl.shooter.engine.graphics;

import pl.shooter.engine.config.models.RenderingConfig;
import pl.shooter.engine.world.MapMetadata;

/**
 * Lighting settings resolved for the map that is about to be played: the base ambient colour
 * plus the flag deciding whether the lighting pass runs at all.
 *
 * <p>Per-map settings from the map's {@code config.json} ({@link MapMetadata.RenderSettings})
 * take precedence over the global {@code rendering.toml} values, which remain the fallback for
 * maps shipped without metadata.
 *
 * <p>The ambient colour is the base the day/night cycle will later modulate, so resolving it in
 * one place keeps that stage from having to know where the value came from.
 */
public record AmbientSettings(float r, float g, float b, float a, float brightness, boolean lightingEnabled) {

    /** Neutral, fully lit ambient — used when neither the map nor the global config says anything. */
    private static final AmbientSettings NEUTRAL = new AmbientSettings(1f, 1f, 1f, 1f, 1f, true);

    /**
     * Resolves the ambient colour for a map, preferring its own {@code render} section and
     * falling back to the global rendering config.
     *
     * @param metadata map metadata, may be {@code null} for maps loaded without it
     * @param fallback global rendering config, may be {@code null}
     */
    public static AmbientSettings from(MapMetadata metadata, RenderingConfig fallback) {
        if (metadata != null && metadata.render != null && metadata.render.ambientColor != null) {
            MapMetadata.RenderSettings.AmbientColor color = metadata.render.ambientColor;
            return new AmbientSettings(color.r, color.g, color.b, color.a, color.brightness,
                    metadata.render.lightingEnabled);
        }

        // No per-map ambient: keep the global look, but still honour a map that switches
        // lighting off entirely.
        boolean lightingEnabled = metadata == null || metadata.render == null || metadata.render.lightingEnabled;
        if (fallback == null || fallback.getAmbientColor() == null) {
            return new AmbientSettings(NEUTRAL.r, NEUTRAL.g, NEUTRAL.b, NEUTRAL.a, NEUTRAL.brightness, lightingEnabled);
        }

        RenderingConfig.AmbientColor color = fallback.getAmbientColor();
        return new AmbientSettings(color.r, color.g, color.b, color.a, color.brightness, lightingEnabled);
    }
}
