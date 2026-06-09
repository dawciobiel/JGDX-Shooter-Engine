package pl.shooter.engine.ai.btree.conditions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import pl.shooter.engine.ai.btree.AIBlackboard;

/**
 * Condition that checks if there is an investigation position in the blackboard.
 */
public class HasInvestigationPos extends LeafTask<AIBlackboard> {

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        return (blackboard.investigationPos != null) ? Status.SUCCEEDED : Status.FAILED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        return task;
    }
}
