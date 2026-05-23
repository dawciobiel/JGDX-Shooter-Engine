package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.badlogic.gdx.ai.pfa.DefaultGraphPath;
import com.badlogic.gdx.ai.pfa.GraphPath;
import pl.shooter.engine.ai.pathfinding.Node;
import pl.shooter.engine.ecs.Component;

public class AIComponent implements Component {
    public enum Behavior { STATIONARY, CHASE, WANDER }
    public Behavior behavior;
    public float detectRange;
    public float speed = 75f; // Default linear speed
    
    // --- New Tactical Parameters ---
    public float preferredRange = 0;    // 0 = close melee, >0 = keep distance
    public boolean stopToShoot = false; // should agent stop when firing?

    // Pathfinding data
    @JsonIgnore
    public GraphPath<Node> currentPath = new DefaultGraphPath<>();
    @JsonIgnore
    public boolean pathUpdated = false;
    @JsonIgnore
    public float pathfindingTimer = 0; 
    @JsonIgnore
    public static final float PATHFINDING_RECALC_INTERVAL = 0.1f; 
    @JsonIgnore
    public int currentPathIndex = 0;
    
    // Attack state
    @JsonIgnore
    public float lastAttackTime = 0;
    public float attackRange = 40f;
    public int attackDamage = 10;
    public float attackRate = 1.0f;

    public AIComponent() {}
    public AIComponent(Behavior behavior, float detectRange) {
        this.behavior = behavior;
        this.detectRange = detectRange;
    }
}
