package pl.shooter.engine.ai.btree.actions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.btree.annotation.TaskAttribute;
import com.badlogic.gdx.ai.steer.behaviors.FollowPath;
import com.badlogic.gdx.ai.steer.utils.paths.LinePath;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

import pl.shooter.engine.ai.pathfinding.Node;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;

/**
 * Walks the route {@code PathfindingSystem} computed, instead of heading straight at the target.
 * <p>
 * <b>Why this exists.</b> Path following was locked inside the legacy {@code AISystem} — since
 * deleted — which skipped
 * every entity that has a {@code BehaviorTreeComponent}. Since nine of the ten enemy prefabs run on
 * behaviour trees, and no tree action reached for a path, {@code PathfindingSystem} was computing
 * A* routes for all of them every {@code PATHFINDING_RECALC_INTERVAL} and <b>every single one was
 * thrown away</b>. The only entity that ever walked a computed path was the slow test target, the
 * one prefab still on the legacy path — so the whole pathfinding subsystem, the navigation graph and
 * its terrain edge weights were being kept nominally alive by a training dummy.
 * <p>
 * {@code LocalAvoidanceSystem} does not make up for it: it slides an entity along an obstacle so it
 * does not stick, which is not the same as routing around a wall.
 * <p>
 * The steering setup is lifted from {@code AISystem} deliberately, values included — {@code LinePath}
 * over the waypoint centres, {@code pathOffset} 25 and {@code predictionTime} 0.2 — so behaviour that
 * was already tuned does not change on the way across.
 * <p>
 * Returns {@code FAILED} when there is no usable path, which is the point: put it in a selector above
 * {@code chasePlayer} and the unit paths when it can and heads straight for the target when it
 * cannot. A path of one node is not usable — that is the unit's own cell.
 */
public class FollowPathAction extends LeafTask<pl.shooter.engine.ai.btree.AIBlackboard> {

    /** Tile size the path nodes are expressed in; waypoints are placed at cell centres. */
    @TaskAttribute
    public float tileSize = 32f;

    /** How far ahead along the path to aim. Straight from {@code AISystem}. */
    @TaskAttribute
    public float pathOffset = 25f;

    /** Seconds of lookahead for the steering behaviour. Straight from {@code AISystem}. */
    @TaskAttribute
    public float predictionTime = 0.2f;

    /** Multiplies {@code VelocityComponent.baseSpeed} while following the path. */
    @TaskAttribute
    public float speedMultiplier = 1.0f;

    @Override
    public Status execute() {
        pl.shooter.engine.ai.btree.AIBlackboard blackboard = getObject();

        AIComponent ai = blackboard.entityManager.getComponent(blackboard.entity, AIComponent.class);
        SteeringComponent steering =
                blackboard.entityManager.getComponent(blackboard.entity, SteeringComponent.class);
        VelocityComponent velocity =
                blackboard.entityManager.getComponent(blackboard.entity, VelocityComponent.class);

        if (ai == null || steering == null || velocity == null) return Status.FAILED;

        // One node is the cell the unit is already standing in, so there is nothing to walk.
        if (ai.currentPath == null || ai.currentPath.getCount() <= 1) return Status.FAILED;

        steering.maxLinearSpeed = velocity.baseSpeed * speedMultiplier;

        // Rebuild only when the path actually changed, or when something else took the wheel —
        // rebuilding every tick would restart the traversal and the unit would crawl on the spot.
        if (ai.pathUpdated || !(steering.behavior instanceof FollowPath)) {
            Array<Vector2> waypoints = new Array<>();
            for (Node node : ai.currentPath) {
                waypoints.add(new Vector2(node.x * tileSize + tileSize / 2f,
                                          node.y * tileSize + tileSize / 2f));
            }
            steering.behavior = new FollowPath<>(steering, new LinePath<>(waypoints, false),
                                                 pathOffset, predictionTime);
            ai.pathUpdated = false;
        }

        return Status.RUNNING;
    }

    @Override
    protected Task<pl.shooter.engine.ai.btree.AIBlackboard> copyTo(
            Task<pl.shooter.engine.ai.btree.AIBlackboard> task) {
        FollowPathAction copy = (FollowPathAction) task;
        copy.tileSize = tileSize;
        copy.pathOffset = pathOffset;
        copy.predictionTime = predictionTime;
        copy.speedMultiplier = speedMultiplier;
        return task;
    }
}
