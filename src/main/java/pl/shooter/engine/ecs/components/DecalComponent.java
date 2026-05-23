package pl.shooter.engine.ecs.components;

import com.badlogic.gdx.graphics.Color;
import pl.shooter.engine.ecs.Component;

/**
 * Data for temporary visual marks on the world (blood, bullet holes).
 */
public class DecalComponent implements Component {
    public enum Type { BLOOD, BULLET_HOLE }
    
    public Type type;
    public float duration;
    public float timer;
    public Color color;
    public float size;

    public DecalComponent() {}

    public DecalComponent(Type type, float duration, Color color, float size) {
        this.type = type;
        this.duration = duration;
        this.timer = 0f;
        this.color = color;
        this.size = size;
    }
}
