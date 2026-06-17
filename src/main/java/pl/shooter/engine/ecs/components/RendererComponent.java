package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.JsonNode;
import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.graphics.CharacterRenderer;

public class RendererComponent implements Component {
    public enum BlendMode {
        NORMAL,
        ADDITIVE
    }

    public String mode = "PROCEDURAL"; // "PROCEDURAL" or "SPRITE"
    public BlendMode blendMode = BlendMode.NORMAL;
    public JsonNode properties;
    
    // Runtime transient field
    @JsonIgnore
    public CharacterRenderer renderer;
}
