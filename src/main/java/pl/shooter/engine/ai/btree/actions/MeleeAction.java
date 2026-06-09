package pl.shooter.engine.ai.btree.actions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.components.IntentComponent;

/**
 * Action that makes the AI attempt a melee attack.
 */
public class MeleeAction extends LeafTask<AIBlackboard> {

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        IntentComponent intent = blackboard.entityManager.getComponent(blackboard.entity, IntentComponent.class);
        if (intent == null) {
            intent = new IntentComponent();
            blackboard.entityManager.addComponent(blackboard.entity, intent);
        }

        intent.wantsToMelee = true;
        return Status.SUCCEEDED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        return task;
    }
}
