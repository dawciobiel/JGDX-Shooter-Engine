package pl.shooter.engine.ecs.components;

import com.badlogic.gdx.graphics.Color;
import pl.shooter.engine.ecs.Component;

/**
 * Stores text data for rendering in the world.
 */
public class TextComponent implements Component {
    public String text;
    public Color color;
    public float size;
    public float lifetime; // How long to show

    public TextComponent() {}

    public TextComponent(String text, Color color, float size, float lifetime) {
        this.text = text;
        this.color = color;
        this.size = size;
        this.lifetime = lifetime;
    }
}
