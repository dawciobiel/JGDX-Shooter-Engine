package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.badlogic.gdx.ai.pfa.DefaultGraphPath;
import com.badlogic.gdx.ai.pfa.GraphPath;
import pl.shooter.engine.ai.pathfinding.Node;
import pl.shooter.engine.ecs.Component;

/**
 * How far an AI unit can see, and the route somebody computed for it.
 * <p>
 * That is all it is now. It used to carry the whole legacy AI: a {@code behavior} enum
 * ({@code STATIONARY}/{@code CHASE}/{@code WANDER}) driving {@code AISystem}, plus tactical and
 * attack parameters. Behaviour trees took over decisions one prefab at a time until every enemy had
 * one, and since {@code AISystem} skipped any entity that had a tree, it was left with nothing at
 * all to process — so that half became unreachable rather than merely unused.
 * <p>
 * Nine fields went with it, and it is worth naming what each duplicated, because the duplication is
 * why none was ever missed:
 * <ul>
 *   <li>{@code behavior} and the {@code Behavior} enum — decisions live in {@code .tree} files and
 *       in {@code DecisionComponent}</li>
 *   <li>{@code speed} — {@code VelocityComponent.baseSpeed}</li>
 *   <li>{@code attackRange}, {@code attackDamage}, {@code attackRate}, {@code lastAttackTime} —
 *       {@code MeleeTraitComponent}, which {@code CombatSystem} actually reads</li>
 *   <li>{@code preferredRange} and {@code stopToShoot} — {@code MovementTraitComponent}; holding a
 *       distance is done by {@code KiteAction}</li>
 *   <li>{@code currentPathIndex} — read by nothing, ever</li>
 * </ul>
 * Six of those nine were declared in the JSON schema and in <b>no data file at all</b>, so dropping
 * them cannot change any entity.
 */
public class AIComponent implements Component {

    /**
     * How far the unit notices the player, in world units.
     * <p>
     * Read by {@code CanSeePlayer}, which gates the whole combat branch of every tree, and by the
     * {@code showEnemySight} debug overlay. It has to cover a unit's firing band or that unit never
     * opens fire — see {@code docs/behavior-trees.md}.
     */
    public float detectRange;

    // Pathfinding state: written by PathfindingSystem, read by FollowPathAction.
    @JsonIgnore
    public GraphPath<Node> currentPath = new DefaultGraphPath<>();
    @JsonIgnore
    public boolean pathUpdated = false;
    @JsonIgnore
    public float pathfindingTimer = 0;
    @JsonIgnore
    public static final float PATHFINDING_RECALC_INTERVAL = 0.1f;

    public AIComponent() {
    }

    public AIComponent(float detectRange) {
        this.detectRange = detectRange;
    }
}
