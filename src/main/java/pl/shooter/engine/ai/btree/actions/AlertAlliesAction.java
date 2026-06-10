package pl.shooter.engine.ai.btree.actions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.btree.annotation.TaskAttribute;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.ai.BehaviorTreeComponent;
import pl.shooter.engine.logging.EngineLoggers;

import java.util.List;

/**
 * Action that notifies nearby allies of the player's position.
 * Configurable via 'range' attribute.
 */
public class AlertAlliesAction extends LeafTask<AIBlackboard> {

    @TaskAttribute
    public float range = 500f;

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        if (blackboard.target == null) return Status.FAILED;

        TransformComponent targetTrans = blackboard.entityManager.getComponent(blackboard.target, TransformComponent.class);
        if (targetTrans == null) return Status.FAILED;

        TransformComponent myTrans = blackboard.entityManager.getComponent(blackboard.entity, TransformComponent.class);
        if (myTrans == null) return Status.FAILED;

        Vector2 playerPos = new Vector2(targetTrans.x, targetTrans.y);

        // Find nearby allies with Behavior Trees
        List<Entity> aiEntities = blackboard.entityManager.getEntitiesWithComponents(BehaviorTreeComponent.class, TransformComponent.class);
        
        int alertedCount = 0;
        for (Entity ally : aiEntities) {
            if (ally.equals(blackboard.entity)) continue;

            TransformComponent allyTrans = blackboard.entityManager.getComponent(ally, TransformComponent.class);
            float dist = Vector2.dst(myTrans.x, myTrans.y, allyTrans.x, allyTrans.y);

            if (dist <= range) {
                BehaviorTreeComponent btc = blackboard.entityManager.getComponent(ally, BehaviorTreeComponent.class);
                if (btc != null && btc.tree != null) {
                    AIBlackboard allyBlackboard = btc.tree.getObject();
                    // Alert the ally!
                    if (allyBlackboard != null) {
                        allyBlackboard.investigationPos = playerPos;
                        alertedCount++;
                    }
                }
            }
        }

        if (alertedCount > 0) {
            EngineLoggers.ENGINE.debug("Entity {} alerted {} allies about player position at {}", blackboard.entity.getId(), alertedCount, playerPos);
        }

        return Status.SUCCEEDED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        AlertAlliesAction copy = (AlertAlliesAction) task;
        copy.range = range;
        return task;
    }
}
