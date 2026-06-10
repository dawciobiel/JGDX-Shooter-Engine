package pl.shooter.engine.graphics;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.ecs.components.RendererComponent;
import pl.shooter.engine.logging.EngineLoggers;

/**
 * Factory for creating character renderers based on RendererComponent configuration.
 */
public class CharacterRendererFactory {
    private static final Logger logger = EngineLoggers.RENDER;
    private static final ObjectMapper mapper = JsonService.getMapper();

    public static CharacterRenderer create(RendererComponent rendererComp, EngineConfig config, AssetService assetService) {
        String mode = config.rendererMode;
        if (mode == null || mode.isEmpty()) {
            mode = rendererComp.mode;
        }
        if (config.debug != null && config.debug.forceRendererMode != null) {
            mode = config.debug.forceRendererMode;
        }

        try {
            logger.debug("Creating renderer for mode: {}", mode);
            if ("PROCEDURAL".equalsIgnoreCase(mode)) {
                if (!rendererComp.properties.has("primaryColor") || !rendererComp.properties.has("radius")) {
                    logger.warn("Procedural renderer properties missing 'primaryColor' or 'radius'. Using defaults for entity.");
                }
                ProceduralSettings settings = mapper.treeToValue(rendererComp.properties, ProceduralSettings.class);
                return new ProceduralCharacterRenderer(settings);
            } else if ("SPRITE".equalsIgnoreCase(mode)) {
                if (assetService == null) {
                    throw new IllegalStateException("AssetService is required to initialize Sprite renderer.");
                }
                if (!rendererComp.properties.has("atlasPath") || !rendererComp.properties.has("regionName")) {
                    logger.error("Sprite renderer missing properties. Properties: {}", rendererComp.properties);
                    throw new IllegalStateException("Sprite renderer requires 'atlasPath' and 'regionName' in properties.");
                }
                SpriteSettings settings = mapper.treeToValue(rendererComp.properties, SpriteSettings.class);
                return new SpriteCharacterRenderer(settings, assetService);
            } else {
                throw new IllegalStateException("Unknown renderer mode: " + mode);
            }
        } catch (Exception e) {
            logger.error("Failed to create renderer: {}", e.getMessage(), e);
            throw new IllegalStateException("Fatal error initializing renderer for mode: " + mode, e);
        }
    }

    public static class ProceduralSettings {
        public String primaryColor;
        public String accentColor;
        public float radius;
        public boolean isCircle = true;
        public boolean useWeaponGraphic;
    }

    public static class SpriteSettings {
        public String atlasPath;
        public String regionName;
        public float width = 32f;
        public float height = 32f;
        public float rotationOffset = -90f;
    }
}
