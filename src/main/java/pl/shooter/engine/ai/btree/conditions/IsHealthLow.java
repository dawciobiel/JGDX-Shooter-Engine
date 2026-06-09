package pl.shooter.engine.ai.btree.conditions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.btree.annotation.TaskAttribute;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.components.HealthComponent;

/**
 * Condition that checks if the AI's health is below a certain threshold.
 */
public class IsHealthLow extends LeafTask<AIBlackboard> {

    @TaskAttribute
    public float threshold = 30f;

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        HealthComponent health = blackboard.entityManager.getComponent(blackboard.entity, HealthComponent.class);
        
        if (health == null) return Status.FAILED;

        if (health.hp <= threshold) {
            return Status.SUCCEEDED;
        }

        return Status.FAILED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        ((IsHealthLow)task).threshold = threshold;
        return task;
    }
}
