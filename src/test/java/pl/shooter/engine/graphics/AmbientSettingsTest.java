package pl.shooter.engine.graphics;

import org.junit.jupiter.api.Test;
import pl.shooter.engine.config.models.RenderingConfig;
import pl.shooter.engine.world.MapMetadata;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers {@link AmbientSettings#from(MapMetadata, RenderingConfig)} — which source wins, and what
 * happens when a map ships without metadata or with a partially filled {@code render} section.
 */
class AmbientSettingsTest {

    private static final float EPS = 1e-6f;

    private static RenderingConfig globalConfig(float r, float g, float b, float a, float brightness) {
        RenderingConfig config = new RenderingConfig();
        RenderingConfig.AmbientColor color = config.getScreen().ambientColor;
        color.r = r;
        color.g = g;
        color.b = b;
        color.a = a;
        color.brightness = brightness;
        return config;
    }

    private static MapMetadata mapWithAmbient(float r, float g, float b, float brightness, boolean lightingEnabled) {
        MapMetadata metadata = new MapMetadata();
        metadata.render.ambientColor.r = r;
        metadata.render.ambientColor.g = g;
        metadata.render.ambientColor.b = b;
        metadata.render.ambientColor.brightness = brightness;
        metadata.render.lightingEnabled = lightingEnabled;
        return metadata;
    }

    private static void assertColor(AmbientSettings settings, float r, float g, float b, float brightness) {
        assertEquals(r, settings.r(), EPS);
        assertEquals(g, settings.g(), EPS);
        assertEquals(b, settings.b(), EPS);
        assertEquals(brightness, settings.brightness(), EPS);
    }

    @Test
    void perMapAmbientWinsOverGlobalConfig() {
        AmbientSettings settings = AmbientSettings.from(
                mapWithAmbient(1.0f, 0.7f, 0.5f, 0.8f, true),
                globalConfig(1f, 1f, 1f, 1f, 1f));

        assertColor(settings, 1.0f, 0.7f, 0.5f, 0.8f);
        assertTrue(settings.lightingEnabled());
    }

    @Test
    void fallsBackToGlobalConfigWithoutMetadata() {
        AmbientSettings settings = AmbientSettings.from(null, globalConfig(0.5f, 0.6f, 0.7f, 1f, 0.9f));

        assertColor(settings, 0.5f, 0.6f, 0.7f, 0.9f);
        assertTrue(settings.lightingEnabled(), "a map without metadata keeps lighting on");
    }

    @Test
    void fallsBackToGlobalConfigWhenRenderSectionIsMissing() {
        MapMetadata metadata = new MapMetadata();
        metadata.render = null;

        AmbientSettings settings = AmbientSettings.from(metadata, globalConfig(0.4f, 0.4f, 0.9f, 1f, 1f));

        assertColor(settings, 0.4f, 0.4f, 0.9f, 1f);
        assertTrue(settings.lightingEnabled());
    }

    @Test
    void fallsBackToGlobalConfigWhenAmbientColorIsMissing() {
        MapMetadata metadata = new MapMetadata();
        metadata.render.ambientColor = null;
        metadata.render.lightingEnabled = false;

        AmbientSettings settings = AmbientSettings.from(metadata, globalConfig(0.2f, 0.3f, 0.4f, 1f, 0.5f));

        assertColor(settings, 0.2f, 0.3f, 0.4f, 0.5f);
        assertFalse(settings.lightingEnabled(), "lightingEnabled is honoured even without a per-map colour");
    }

    @Test
    void lightingCanBeSwitchedOffPerMap() {
        AmbientSettings settings = AmbientSettings.from(
                mapWithAmbient(1f, 1f, 1f, 1f, false),
                globalConfig(1f, 1f, 1f, 1f, 1f));

        assertFalse(settings.lightingEnabled());
    }

    @Test
    void neutralAmbientWhenNeitherSourceIsAvailable() {
        AmbientSettings settings = AmbientSettings.from(null, null);

        assertColor(settings, 1f, 1f, 1f, 1f);
        assertEquals(1f, settings.a(), EPS);
        assertTrue(settings.lightingEnabled());
    }
}
