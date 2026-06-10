package pl.shooter.engine.ai.btree.actions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.btree.annotation.TaskAttribute;
import com.badlogic.gdx.ai.steer.behaviors.Arrive;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.logging.EngineLoggers;

/**
 * Action that makes the AI move towards the investigation position.
 * Configurable via 'speed' and 'arrivalTolerance'.
 */
public class InvestigateAction extends LeafTask<AIBlackboard> {

    @TaskAttribute
    public float speed = 50f;
    @TaskAttribute
    public float arrivalTolerance = 32f;

    private boolean logStarted = false;

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        if (blackboard.investigationPos == null) {
            logStarted = false;
            return Status.FAILED;
        }

        SteeringComponent steering = blackboard.entityManager.getComponent(blackboard.entity, SteeringComponent.class);
        TransformComponent myTrans = blackboard.entityManager.getComponent(blackboard.entity, TransformComponent.class);
        if (steering == null || myTrans == null) return Status.FAILED;

        if (!logStarted) {
            EngineLoggers.ENGINE.debug("Entity {} starting investigation of position {}", blackboard.entity.getId(), blackboard.investigationPos);
            logStarted = true;
        }

        float dist = Vector2.dst(myTrans.x, myTrans.y, blackboard.investigationPos.x, blackboard.investigationPos.y);
        
        if (dist <= arrivalTolerance) {
            EngineLoggers.ENGINE.debug("Entity {} reached investigation position {}", blackboard.entity.getId(), blackboard.investigationPos);
            blackboard.investigationPos = null; // Reached!
            logStarted = false;
            return Status.SUCCEEDED;
        }

        steering.maxLinearSpeed = speed;

        if (!(steering.behavior instanceof Arrive)) {
            steering.behavior = new Arrive<>(steering, new SimpleLocation(blackboard.investigationPos.x, blackboard.investigationPos.y))
                .setArrivalTolerance(arrivalTolerance)
                .setDecelerationRadius(arrivalTolerance * 2f);
        } else {
            ((SimpleLocation)((Arrive<Vector2>)steering.behavior).getTarget()).set(blackboard.investigationPos.x, blackboard.investigationPos.y);
        }

        return Status.SUCCEEDED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        InvestigateAction copy = (InvestigateAction) task;
        copy.speed = speed;
        copy.arrivalTolerance = arrivalTolerance;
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
