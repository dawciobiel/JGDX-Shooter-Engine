package pl.shooter.engine.ecs.components.ai;

import pl.shooter.engine.ecs.Component;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores the dynamic configuration of AI actions and the current active states.
 */
public class DecisionComponent implements Component {
    public List<AIActionConfig> actions = new ArrayList<>();
    
    // Concurrent AI states
    public boolean wantsToShoot = false;
    public boolean wantsToMelee = false;
    public boolean wantsToChase = false;
    public boolean wantsToFlee = false;

    public DecisionComponent() {}

    public static class AIActionConfig {
        public String type;       // "SHOOT", "MELEE", "CHASE", "FLEE"
        public float weight = 1.0f;
        public float minRange = 0f;
        public float maxRange = 1000f;
        public float randomness = 0.1f;
    }
}
