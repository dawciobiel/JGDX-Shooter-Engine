package pl.shooter.engine.ai.btree.actions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ai.btree.GlobalBlackboard;
import pl.shooter.engine.ecs.components.TransformComponent;

/**
 * Action that shares the player's current position with all other AI units via the global blackboard.
 */
public class SpottedPlayerAction extends LeafTask<AIBlackboard> {

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        if (blackboard.target == null) return Status.FAILED;

        TransformComponent targetTrans = blackboard.entityManager.getComponent(blackboard.target, TransformComponent.class);
        if (targetTrans == null) return Status.FAILED;

        // Share knowledge!
        blackboard.global.put(GlobalBlackboard.PLAYER_LAST_POS, new Vector2(targetTrans.x, targetTrans.y));
        blackboard.global.put(GlobalBlackboard.PLAYER_SPOTTED_TIME, 0f); // Could use a global timer if available

        return Status.SUCCEEDED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        return task;
    }
}
