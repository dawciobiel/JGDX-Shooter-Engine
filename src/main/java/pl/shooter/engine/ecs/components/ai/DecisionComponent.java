package pl.shooter.engine.ecs.components.ai;

import pl.shooter.engine.ecs.Component;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores the dynamic configuration of AI actions and the current chosen action.
 */
public class DecisionComponent implements Component {
    public List<AIActionConfig> actions = new ArrayList<>();
    
    public String activeActionType = "IDLE";
    public float confidence = 0f;

    public DecisionComponent() {}

    public static class AIActionConfig {
        public String type;       // "SHOOT", "MELEE", "FLEE", etc.
        public float weight = 1.0f;
        public float minRange = 0f;
        public float maxRange = 1000f;
        public float randomness = 0.1f; // 0 to 1
    }
}
