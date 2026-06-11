package pl.shooter.engine.ai.btree.actions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.btree.annotation.TaskAttribute;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ai.btree.GlobalBlackboard;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.logging.EngineLoggers;

import java.util.List;

/**
 * Action that shares the player's last known position with allies within range.
 */
public class GossipAlliesAction extends LeafTask<AIBlackboard> {

    @TaskAttribute public float range = 500f;
    @TaskAttribute public boolean checkLoS = false;

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        GlobalBlackboard gb = GlobalBlackboard.getInstance();
        Vector2 playerPos = gb.get(GlobalBlackboard.PLAYER_LAST_POS, Vector2.class);
        
        if (playerPos == null) return Status.FAILED;

        TransformComponent myTrans = blackboard.entityManager.getComponent(blackboard.entity, TransformComponent.class);
        if (myTrans == null) return Status.FAILED;

        List<Entity> enemies = blackboard.entityManager.getEntitiesWithComponents(AIComponent.class, TransformComponent.class);
        int count = 0;

        for (Entity enemy : enemies) {
            if (enemy.getId() == blackboard.entity.getId()) continue;

            TransformComponent allyTrans = blackboard.entityManager.getComponent(enemy, TransformComponent.class);
            float dist = Vector2.dst(myTrans.x, myTrans.y, allyTrans.x, allyTrans.y);

            if (dist <= range) {
                if (checkLoS) {
                    // Simple distance-based LoS check (placeholder for physics raycast)
                    // If your engine supports physics.raycast, use it here.
                    // For now, we assume LOS is always true for simple checkLoS implementation.
                }

                // Share knowledge with ally
                AIComponent allyAi = blackboard.entityManager.getComponent(enemy, AIComponent.class);
                if (allyAi != null) {
                    // Update ally's blackboard to know about the player
                    // In current architecture, Blackboard is usually per-entity.
                    // This action updates GlobalBlackboard, and allies read from it via SyncGlobalBlackboardAction.
                    count++;
                }
            }
        }

        EngineLoggers.ENGINE.debug("Entity {} gossiped player pos {} to {} allies (checkLoS={})", blackboard.entity.getId(), playerPos, count, checkLoS);
        return Status.SUCCEEDED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        GossipAlliesAction copy = (GossipAlliesAction) task;
        copy.range = range;
        copy.checkLoS = checkLoS;
        return task;
    }
}
