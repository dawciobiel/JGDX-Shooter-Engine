package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.graphics.CharacterRenderer;

/**
 * Component that holds a character renderer strategy.
 */
public class CharacterRendererComponent implements Component {
    public enum Type { SPRITE, PROCEDURAL }
    
    public Type type = Type.SPRITE;
    
    // Config for procedural
    public String primaryColor = "#FFFFFF";
    public String accentColor = "#FF0000";
    public float radius = 16f;
    public boolean useWeaponGraphic = true;

    @JsonIgnore
    public CharacterRenderer renderer;

    public CharacterRendererComponent() {} 
    public CharacterRendererComponent(CharacterRenderer renderer) {
        this.renderer = renderer;
    }
}
