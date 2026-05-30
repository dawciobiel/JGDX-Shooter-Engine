package pl.shooter.engine.ecs.components;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.fasterxml.jackson.annotation.JsonIgnore;
import pl.shooter.engine.ecs.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Stores multiple animations for an entity.
 */
public class AnimationComponent implements Component {
    public enum State {
        IDLE,
        MOVE,
        SHOOT,
        MELEE,
        HIT,
        TAUNT,
        DIE
    }

    public static class AnimationData {
        public String type; // "SHEET" or "FILES"
        public String path; // Path to sheet or prefix for files
        public int count;   // Number of frames
        public int rows;    // For SHEET type
        public int cols;    // For SHEET type
        public float frameDuration = 0.1f;
        public String region; // For ATLAS_REGION type if supported
        public boolean looping = true;
    }

    public Map<State, AnimationData> config = new HashMap<>();

    @JsonIgnore
    public Map<State, Animation<TextureRegion>> animations = new HashMap<>();
    public State currentState = State.IDLE;
    public float stateTime = 0f;
    public boolean looping = true;

    public float width = 32f;
    public float height = 32f;

    public AnimationComponent() {}
    public AnimationComponent(float width, float height) {
        this.width = width;
        this.height = height;
    }

    public void addAnimation(State state, Animation<TextureRegion> animation) {
        animations.put(state, animation);
    }

    public TextureRegion getCurrentKeyFrame() {
        Animation<TextureRegion> anim = animations.get(currentState);
        return (anim != null) ? anim.getKeyFrame(stateTime, looping) : null;
    }
}
