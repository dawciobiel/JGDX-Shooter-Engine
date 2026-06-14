package pl.shooter.engine.ai.btree.actions;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.btree.annotation.TaskAttribute;
import com.badlogic.gdx.ai.steer.behaviors.Flee;
import com.badlogic.gdx.ai.steer.behaviors.Seek;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.ecs.components.ColliderComponent;

/**
 * Action that makes the AI maintain a specific range from the target.
 * It flees if too close and seeks if too far.
 */
public class KiteAction extends LeafTask<AIBlackboard> {

    @TaskAttribute
    public float minRange = 250f;
    @TaskAttribute
    public float maxRange = 450f;
    @TaskAttribute
    public float speedMultiplier = 1.0f;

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

        float dx = myTrans.x - targetTrans.x;
        float dy = myTrans.y - targetTrans.y;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);

        steering.maxLinearSpeed = velocity.baseSpeed * speedMultiplier;

        if (dist < minRange) {
            // Too close - flee
            if (!(steering.behavior instanceof Flee)) {
                steering.behavior = new Flee<>(steering, new SimpleLocation(targetTrans.x, targetTrans.y));
            } else {
                ((SimpleLocation)((Flee<Vector2>)steering.behavior).getTarget()).set(targetTrans.x, targetTrans.y);
            }
            
            // Collision check: if fleeing into a wall, maybe we should stop or try to slide
            if (blackboard.map != null) {
                Vector2 fleePos = new Vector2(myTrans.x, myTrans.y).add(new Vector2(dx, dy).nor().scl(50f));
                ColliderComponent collider = blackboard.entityManager.getComponent(blackboard.entity, ColliderComponent.class);
                float radius = collider != null ? collider.radius : 15f;
                if (!blackboard.map.isAreaWalkable(fleePos.x, fleePos.y, radius)) {
                    // Fleeing into wall, just stop and fight or let other behaviors handle it
                    steering.behavior = null;
                }
            }
        } else if (dist > maxRange) {
            // Too far - seek
            if (!(steering.behavior instanceof Seek)) {
                steering.behavior = new Seek<>(steering, new SimpleLocation(targetTrans.x, targetTrans.y));
            } else {
                ((SimpleLocation)((Seek<Vector2>)steering.behavior).getTarget()).set(targetTrans.x, targetTrans.y);
            }
        } else {
            // In sweet spot - stop moving
            steering.behavior = null;
            return Status.SUCCEEDED;
        }

        return Status.RUNNING;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        KiteAction copy = (KiteAction) task;
        copy.minRange = minRange;
        copy.maxRange = maxRange;
        copy.speedMultiplier = speedMultiplier;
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
