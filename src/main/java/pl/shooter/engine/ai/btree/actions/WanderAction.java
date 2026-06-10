package pl.shooter.engine.ai.btree.actions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.steer.behaviors.Wander;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;

/**
 * Action that makes the AI wander around aimlessly.
 */
public class WanderAction extends LeafTask<AIBlackboard> {

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        SteeringComponent steering = blackboard.entityManager.getComponent(blackboard.entity, SteeringComponent.class);
        VelocityComponent velocity = blackboard.entityManager.getComponent(blackboard.entity, VelocityComponent.class);
        
        if (steering == null || velocity == null) return Status.FAILED;

        if (!(steering.behavior instanceof Wander)) {
            steering.maxLinearSpeed = 30f; // Slower wander speed
            steering.behavior = new Wander<>(steering)
                .setWanderRadius(40f)
                .setWanderOffset(80f)
                .setWanderOrientation(0f)
                .setWanderRate(0.8f);
        }

        return Status.SUCCEEDED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        return task;
    }
}
