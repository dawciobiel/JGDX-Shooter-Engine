package pl.shooter.engine.ai.btree.actions;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.btree.annotation.TaskAttribute;
import com.badlogic.gdx.ai.steer.behaviors.Seek;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.ecs.components.ColliderComponent;

/**
 * Action that makes the AI dodge/strafe left/right relative to its target (player)
 * to avoid projectiles and be harder to hit.
 */
public class DodgeAction extends LeafTask<AIBlackboard> {

    @TaskAttribute
    public float strafeDistance = 120f; // Distance to offset sideways
    @TaskAttribute
    public float changeDirectionInterval = 1.5f; // Time in seconds between direction switches
    @TaskAttribute
    public float speedMultiplier = 1.2f; // Sprints while dodging
    @TaskAttribute
    public float preferredRange = 300f; // AI tries to keep this distance from target while dodging

    private float timeSinceLastDirChange = 0;
    private int direction = 1; // 1 = right/clockwise, -1 = left/counter-clockwise

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        if (blackboard.target == null) return Status.FAILED;

        SteeringComponent steering = blackboard.entityManager.getComponent(blackboard.entity, SteeringComponent.class);
        TransformComponent myTrans = blackboard.entityManager.getComponent(blackboard.entity, TransformComponent.class);
        VelocityComponent velocity = blackboard.entityManager.getComponent(blackboard.entity, VelocityComponent.class);

        if (steering == null || myTrans == null || velocity == null) return Status.FAILED;

        TransformComponent targetTrans = blackboard.entityManager.getComponent(blackboard.target, TransformComponent.class);
        if (targetTrans == null) return Status.FAILED;

        float dt = Gdx.graphics != null ? Gdx.graphics.getDeltaTime() : 0.016f;
        timeSinceLastDirChange += dt;

        // 1. Periodically switch direction to be unpredictable
        if (timeSinceLastDirChange >= changeDirectionInterval) {
            direction *= -1;
            timeSinceLastDirChange = 0;
        }

        // 2. Compute vectors to player
        float dx = myTrans.x - targetTrans.x;
        float dy = myTrans.y - targetTrans.y;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);

        if (dist == 0) {
            // Edge case: exactly on target, avoid division by zero
            dx = 1;
            dy = 0;
            dist = 1;
        }

        // Normalized vector from player to AI (direction of push-out)
        float nx = dx / dist;
        float ny = dy / dist;

        // Perpendicular vector (tangent to circle around player)
        // (nx, ny) perpendicular is (-ny, nx)
        float tx = -ny;
        float ty = nx;

        // Target position = player_pos + normal_vector * preferredRange + tangent_vector * strafeDistance * direction
        float targetX = targetTrans.x + nx * preferredRange + tx * strafeDistance * direction;
        float targetY = targetTrans.y + ny * preferredRange + ty * strafeDistance * direction;

        // 3. Collision check: if the target location is not walkable, try switching direction
        if (blackboard.map != null) {
            ColliderComponent collider = blackboard.entityManager.getComponent(blackboard.entity, ColliderComponent.class);
            float radius = collider != null ? collider.radius : 15f;
            if (!blackboard.map.isAreaWalkable(targetX, targetY, radius)) {
                // Instantly try the opposite direction
                direction *= -1;
                timeSinceLastDirChange = 0;
                targetX = targetTrans.x + nx * preferredRange + tx * strafeDistance * direction;
                targetY = targetTrans.y + ny * preferredRange + ty * strafeDistance * direction;
            }
        }

        // 4. Update steering behavior
        steering.maxLinearSpeed = velocity.baseSpeed * speedMultiplier;

        if (!(steering.behavior instanceof Seek)) {
            steering.behavior = new Seek<>(steering, new SimpleLocation(targetX, targetY));
        } else {
            ((SimpleLocation)((Seek<Vector2>)steering.behavior).getTarget()).set(targetX, targetY);
        }

        return Status.SUCCEEDED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        DodgeAction copy = (DodgeAction) task;
        copy.strafeDistance = strafeDistance;
        copy.changeDirectionInterval = changeDirectionInterval;
        copy.speedMultiplier = speedMultiplier;
        copy.preferredRange = preferredRange;
        return task;
    }

    private static class SimpleLocation implements com.badlogic.gdx.ai.utils.Location<Vector2> {
        private final Vector2 pos = new Vector2();
        public SimpleLocation(float x, float y) { pos.set(x, y); }
        public void set(float x, float y) { pos.set(x, y); }
        @Override public Vector2 getPosition() { return pos; }
        @Override public float getOrientation() { return 0; }
        @Override public void setOrientation(float orientation) {}
        @Override public float vectorToAngle(Vector2 vector) { return 0; }
        @Override public Vector2 angleToVector(Vector2 outVector, float angle) { return outVector; }
        @Override public com.badlogic.gdx.ai.utils.Location<Vector2> newLocation() { return null; }
    }
}
