package pl.shooter.engine.ai.btree.actions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ai.btree.GlobalBlackboard;

/**
 * Action that checks the GlobalBlackboard for new player position updates
 * and updates the local AIBlackboard's investigation position if a new one is found.
 */
public class SyncGlobalBlackboardAction extends LeafTask<AIBlackboard> {

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        
        Vector2 globalPlayerPos = blackboard.global.get(GlobalBlackboard.PLAYER_LAST_POS, Vector2.class);
        
        // If there is new info in the global blackboard, update local knowledge
        if (globalPlayerPos != null) {
            // Basic logic: if we don't have an investigation pos, or it's different, update it.
            if (blackboard.investigationPos == null || !blackboard.investigationPos.equals(globalPlayerPos)) {
                blackboard.investigationPos = new Vector2(globalPlayerPos);
                return Status.SUCCEEDED;
            }
        }

        return Status.FAILED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        return task;
    }
}
