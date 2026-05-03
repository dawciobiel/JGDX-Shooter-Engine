package pl.shooter.engine.graphics;

import pl.shooter.engine.ecs.components.CharacterRendererComponent;

/**
 * Factory for creating character renderers based on component configuration.
 */
public class CharacterRendererFactory {
    public static CharacterRenderer create(CharacterRendererComponent component) {
        if (component == null) {
            return new SpriteCharacterRenderer();
        }

        if (component.type == CharacterRendererComponent.Type.PROCEDURAL) {
            return new ProceduralCharacterRenderer(component);
        }

        // Default to sprite renderer
        return new SpriteCharacterRenderer();
    }
}
