package pl.shooter.engine.ai.btree.actions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.components.IntentComponent;
import pl.shooter.engine.ecs.components.TransformComponent;

/**
 * Action that makes the AI shoot at its current target.
 */
public class ShootAction extends LeafTask<AIBlackboard> {

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        if (blackboard.target == null) return Status.FAILED;

        IntentComponent intent = blackboard.entityManager.getComponent(blackboard.entity, IntentComponent.class);
        if (intent == null) {
            intent = new IntentComponent();
            blackboard.entityManager.addComponent(blackboard.entity, intent);
        }

        TransformComponent targetTrans = blackboard.entityManager.getComponent(blackboard.target, TransformComponent.class);
        if (targetTrans == null) return Status.FAILED;

        intent.wantsToShoot = true;
        intent.targetX = targetTrans.x;
        intent.targetY = targetTrans.y;

        return Status.SUCCEEDED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        return task;
    }
}
