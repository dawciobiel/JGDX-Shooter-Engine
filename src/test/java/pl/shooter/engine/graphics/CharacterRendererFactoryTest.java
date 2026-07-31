package pl.shooter.engine.graphics;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.ecs.components.RendererComponent;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Covers what happens when the renderer mode an entity is given cannot be honoured.
 * <p>
 * Nothing catches an exception out of {@link CharacterRendererFactory} — {@code PrefabEntityBuilder}
 * and {@code SaveService} both call it straight — so every case here used to end the process. The
 * knife did exactly that on its first swing: a projectile with only procedural properties, under a
 * global {@code rendererMode = "SPRITE"} that overrode them.
 * <p>
 * No OpenGL context is needed for any of this. {@link SpriteCharacterRenderer} reaches the graphics
 * only through {@link AssetService}, which is mocked, and {@link ProceduralCharacterRenderer} touches
 * nothing but {@code Color} arithmetic.
 */
class CharacterRendererFactoryTest {

    private static final String ATLAS = "data/textures/entities/projectiles/blade/blade.atlas";

    private static RendererComponent renderer(String mode, String propertiesJson) {
        RendererComponent component = new RendererComponent();
        component.mode = mode;
        try {
            component.properties = JsonService.getMapper().readTree(propertiesJson);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return component;
    }

    private static EngineConfig config(String globalMode) {
        EngineConfig config = new EngineConfig();
        config.rendererMode = globalMode;
        return config;
    }

    /** An AssetService that resolves the atlas and finds the region — the everything-present case. */
    private static AssetService workingAssets() {
        AssetService assets = mock(AssetService.class);
        when(assets.resolvePath(anyString(), anyString())).thenReturn("assets/" + ATLAS);
        when(assets.getAtlasRegion(anyString(), anyString()))
                .thenReturn(mock(com.badlogic.gdx.graphics.g2d.TextureRegion.class));
        return assets;
    }

    @Test
    void spriteModeWithEverythingPresentStillGivesASprite() {
        // The fallback must not have become the normal path.
        RendererComponent component = renderer("SPRITE",
                "{\"atlasPath\":\"" + ATLAS + "\",\"regionName\":\"idle\"}");

        CharacterRenderer result = CharacterRendererFactory.create(component, config("SPRITE"), workingAssets());

        assertInstanceOf(SpriteCharacterRenderer.class, result);
    }

    @Test
    void spriteModeWithoutAnAtlasFallsBackInsteadOfKillingTheGame() {
        // This is the knife. Procedural properties only, global mode SPRITE overriding them.
        RendererComponent component = renderer("PROCEDURAL", "{\"primaryColor\":\"#FF0000\",\"radius\":8}");

        CharacterRenderer result = CharacterRendererFactory.create(component, config("SPRITE"), workingAssets());

        assertInstanceOf(ProceduralCharacterRenderer.class, result);
    }

    @Test
    void anAtlasThatIsDeclaredButMissingFromDiskFallsBackToo() {
        // The three unfinished weapons are in this state: the prefab names an atlas, the file is not
        // in the repository. Declaring one was never a workaround for the case above.
        AssetService assets = mock(AssetService.class);
        when(assets.resolvePath(anyString(), anyString())).thenReturn(null);
        RendererComponent component = renderer("SPRITE",
                "{\"atlasPath\":\"data/textures/entities/weapons/c4_kit.atlas\",\"regionName\":\"idle\"}");

        CharacterRenderer result = CharacterRendererFactory.create(component, config("SPRITE"), assets);

        assertInstanceOf(ProceduralCharacterRenderer.class, result);
    }

    @Test
    void anAtlasWithoutTheNamedRegionFallsBackAsWell() {
        // AssetService.getAtlasRegion throws "Region not found" here, which used to be just as fatal
        // as a missing file — an empty atlas would only have changed the message.
        AssetService assets = mock(AssetService.class);
        when(assets.resolvePath(anyString(), anyString())).thenReturn("assets/" + ATLAS);
        when(assets.getAtlasRegion(anyString(), anyString()))
                .thenThrow(new IllegalStateException("Region 'walk' not found in atlas: " + ATLAS));
        RendererComponent component = renderer("SPRITE",
                "{\"atlasPath\":\"" + ATLAS + "\",\"regionName\":\"walk\"}");

        CharacterRenderer result = CharacterRendererFactory.create(component, config("SPRITE"), assets);

        assertInstanceOf(ProceduralCharacterRenderer.class, result);
    }

    @Test
    void spriteModeWithNoAssetServiceAtAllFallsBack() {
        RendererComponent component = renderer("SPRITE",
                "{\"atlasPath\":\"" + ATLAS + "\",\"regionName\":\"idle\"}");

        CharacterRenderer result = CharacterRendererFactory.create(component, config("SPRITE"), null);

        assertInstanceOf(ProceduralCharacterRenderer.class, result);
    }

    @Test
    void anEntityDeclaringNoProceduralParametersIsStillBuilt() {
        // The point of the fallback is a visible placeholder: ProceduralCharacterRenderer substitutes
        // a white circle of radius 16, so an entity with nothing declared does not vanish.
        RendererComponent component = renderer("PROCEDURAL", "{}");

        CharacterRenderer result = CharacterRendererFactory.create(component, config("PROCEDURAL"), null);

        assertInstanceOf(ProceduralCharacterRenderer.class, result);
    }

    @Test
    void proceduralPropertiesOfTheWrongTypeDoNotPropagate() {
        // radius as a string will not map. There is no fallback below procedural, so this must still
        // produce a renderer rather than an exception.
        RendererComponent component = renderer("PROCEDURAL", "{\"primaryColor\":\"#FFFFFF\",\"radius\":\"big\"}");

        CharacterRenderer result = CharacterRendererFactory.create(component, config("PROCEDURAL"), null);

        assertNotNull(result);
        assertInstanceOf(ProceduralCharacterRenderer.class, result);
    }

    @Test
    void theGlobalModeStillOutranksTheEntitysOwnDeclaration() {
        // Unchanged behaviour, asserted so the fallback cannot be mistaken for the entity field
        // starting to work: this entity asks for PROCEDURAL and gets a sprite because the global
        // mode says SPRITE and its graphics happen to resolve.
        RendererComponent component = renderer("PROCEDURAL",
                "{\"atlasPath\":\"" + ATLAS + "\",\"regionName\":\"idle\",\"primaryColor\":\"#FF0000\",\"radius\":8}");

        CharacterRenderer result = CharacterRendererFactory.create(component, config("SPRITE"), workingAssets());

        assertInstanceOf(SpriteCharacterRenderer.class, result);
    }

    @Test
    void anEmptyGlobalModeLetsTheEntityDecide() {
        RendererComponent component = renderer("PROCEDURAL", "{\"primaryColor\":\"#00FF00\",\"radius\":12}");

        CharacterRenderer result = CharacterRendererFactory.create(component, config(""), workingAssets());

        assertInstanceOf(ProceduralCharacterRenderer.class, result);
    }

    @Test
    void forceRendererModeOutranksTheGlobalMode() {
        // The debug switch has to keep working, including in the direction that needs the fallback.
        RendererComponent component = renderer("SPRITE",
                "{\"atlasPath\":\"" + ATLAS + "\",\"regionName\":\"idle\"}");
        EngineConfig config = config("SPRITE");
        config.debug.forceRendererMode = "PROCEDURAL";

        CharacterRenderer result = CharacterRendererFactory.create(component, config, workingAssets());

        assertInstanceOf(ProceduralCharacterRenderer.class, result);
    }

    @Test
    void anUnknownModeIsStillFatal() {
        // A typo in engine.toml or a prefab is a configuration error, not missing content. Degrading
        // it to a placeholder would hide the typo behind a white circle.
        RendererComponent component = renderer("SPRITE", "{\"primaryColor\":\"#FFFFFF\",\"radius\":8}");

        assertThrows(IllegalStateException.class,
                () -> CharacterRendererFactory.create(component, config("SPRTIE"), workingAssets()));
    }
}
