package pl.shooter.engine.ai.btree.conditions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.btree.annotation.TaskAttribute;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.components.TransformComponent;

/**
 * Condition that checks if the target is within a specific distance range.
 */
public class IsWithinRange extends LeafTask<AIBlackboard> {

    @TaskAttribute
    public float min = 0;
    @TaskAttribute
    public float max = 100;

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        if (blackboard.target == null) return Status.FAILED;

        TransformComponent t1 = blackboard.entityManager.getComponent(blackboard.entity, TransformComponent.class);
        TransformComponent t2 = blackboard.entityManager.getComponent(blackboard.target, TransformComponent.class);
        
        if (t1 == null || t2 == null) return Status.FAILED;

        float dist = Vector2.dst(t1.x, t1.y, t2.x, t2.y);
        if (dist >= min && dist <= max) {
            return Status.SUCCEEDED;
        }

        return Status.FAILED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        IsWithinRange copy = (IsWithinRange) task;
        copy.min = min;
        copy.max = max;
        return task;
    }
}
