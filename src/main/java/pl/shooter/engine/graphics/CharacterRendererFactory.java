package pl.shooter.engine.graphics;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.ecs.components.RendererComponent;
import pl.shooter.engine.logging.EngineLoggers;

/**
 * Builds the renderer for an entity from its {@link RendererComponent} and the engine configuration.
 * <p>
 * Which mode wins is decided in {@link #resolveMode}; what happens when that mode cannot be honoured
 * is decided in {@link #create}. The second half is the load-bearing one: a sprite mode that cannot
 * find its graphics <em>degrades to procedural</em> rather than throwing. Nothing catches an
 * exception from here — {@code PrefabEntityBuilder} and {@code SaveService} both call it straight — so
 * before this, one prefab pointing at graphics that do not exist took the whole application down the
 * first time that entity was spawned. That is how {@code PROJECTILE_blade} killed the game on the
 * first knife swing, and three unfinished weapons still declare atlases that are not in the
 * repository.
 * <p>
 * Unfinished graphics are a normal state of this project, so an entity with no usable texture should
 * show a placeholder shape and keep the engine testable while the art is still missing.
 */
public class CharacterRendererFactory {
    private static final Logger logger = EngineLoggers.RENDER;
    private static final ObjectMapper mapper = JsonService.getMapper();

    private static final String PROCEDURAL = "PROCEDURAL";
    private static final String SPRITE = "SPRITE";

    public static CharacterRenderer create(RendererComponent rendererComp, EngineConfig config, AssetService assetService) {
        String mode = resolveMode(rendererComp, config);
        logger.trace("Creating renderer for mode: {}", mode);

        if (SPRITE.equalsIgnoreCase(mode)) {
            CharacterRenderer sprite = trySprite(rendererComp, assetService);
            if (sprite != null) {
                return sprite;
            }
            // trySprite has already warned with the specific reason. Fall through to a placeholder
            // shape rather than fail; see the class comment for why this is not fail-fast.
            mode = PROCEDURAL;
        }

        if (PROCEDURAL.equalsIgnoreCase(mode)) {
            return createProcedural(rendererComp);
        }

        // A mode that is neither is a typo in engine.toml or in a prefab, not missing content, and
        // guessing which of the two was meant would bury it. This one still throws.
        throw new IllegalStateException("Unknown renderer mode: " + mode);
    }

    /**
     * The global {@code rendererMode} outranks the entity's own declaration; {@code
     * debug.forceRendererMode} outranks both and stays a debugging tool ("null = follow entity
     * config").
     * <p>
     * Note what that ordering means for {@code RendererComponent.mode}: with a global mode set — and
     * {@code engine.toml} sets {@code SPRITE} — an entity asking for {@code PROCEDURAL} is overruled.
     * {@code templates/base/weapon_procedural_base.json} is in exactly that position, so the
     * flamethrower has always drawn as a sprite despite asking otherwise. Whether the per-entity field
     * should keep any meaning is an open question recorded in docs/tasks.md; this class does not
     * settle it, it only stops the combination from being fatal.
     */
    private static String resolveMode(RendererComponent rendererComp, EngineConfig config) {
        String mode = config.rendererMode;
        if (mode == null || mode.isEmpty()) {
            mode = rendererComp.mode;
        }
        if (config.debug != null && config.debug.forceRendererMode != null) {
            mode = config.debug.forceRendererMode;
        }
        return mode;
    }

    /**
     * Attempts a sprite renderer, returning {@code null} when one cannot be built.
     * <p>
     * Every way this can fail is a construction-time check inside {@link SpriteCharacterRenderer}: no
     * {@code atlasPath}, no {@code regionName}, an atlas file that does not resolve, or a
     * {@code regionName} the atlas does not contain. Catching around the constructor therefore covers
     * all four — which matters, because a declared-but-missing atlas was every bit as fatal as no
     * declaration at all. Substituting an empty atlas was never a workaround; it only changed the
     * exception message.
     */
    private static CharacterRenderer trySprite(RendererComponent rendererComp, AssetService assetService) {
        if (assetService == null) {
            logger.warn("No AssetService available; rendering procedurally instead of as a sprite.");
            return null;
        }
        try {
            SpriteSettings settings = mapper.treeToValue(rendererComp.properties, SpriteSettings.class);
            return new SpriteCharacterRenderer(settings, assetService);
        } catch (Exception e) {
            // WARN rather than ERROR on purpose: missing graphics are an expected state here and the
            // entity still appears on screen. Loud enough to notice, not loud enough to read as broken.
            logger.warn("Sprite renderer unavailable ({}), falling back to procedural. Properties: {}",
                    e.getMessage(), rendererComp.properties);
            return null;
        }
    }

    /**
     * The placeholder path, and the one that must not fail.
     * <p>
     * Missing {@code primaryColor} and {@code radius} are only logged, because
     * {@link ProceduralCharacterRenderer} substitutes a white circle of radius 16 for them. An entity
     * declaring no procedural parameters at all is therefore still visible, which is what makes this
     * usable as a fallback rather than a silent disappearance.
     */
    private static CharacterRenderer createProcedural(RendererComponent rendererComp) {
        if (!rendererComp.properties.has("primaryColor") || !rendererComp.properties.has("radius")) {
            logger.warn("Procedural renderer properties missing 'primaryColor' or 'radius'. Using defaults for entity.");
        }
        try {
            ProceduralSettings settings = mapper.treeToValue(rendererComp.properties, ProceduralSettings.class);
            return new ProceduralCharacterRenderer(settings);
        } catch (Exception e) {
            // Properties that will not map at all — a string where a number belongs, say. There is no
            // fallback below this one, so build from the renderer's own defaults rather than hand a
            // malformed prefab back to the caller as an exception.
            logger.warn("Procedural properties unreadable ({}); using renderer defaults. Properties: {}",
                    e.getMessage(), rendererComp.properties);
            return new ProceduralCharacterRenderer(null);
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
