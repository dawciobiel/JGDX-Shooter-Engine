package pl.shooter.engine.ecs.components;

import com.badlogic.gdx.graphics.Color;
import pl.shooter.engine.ecs.Component;

public class ObjectRendererComponent implements Component {
    public Color color;
    public float radius;
    public boolean isCircle;

    public ObjectRendererComponent() {} // Required for JSON
    public ObjectRendererComponent(Color color, float radius, boolean isCircle) {
        this.color = color;
        this.radius = radius;
        this.isCircle = isCircle;
    }
}
