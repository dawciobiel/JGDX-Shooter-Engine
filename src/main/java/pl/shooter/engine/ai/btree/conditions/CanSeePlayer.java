package pl.shooter.engine.ai.btree.conditions;

import com.badlogic.gdx.ai.btree.LeafTask;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.logging.EngineLoggers;

import java.util.List;

/**
 * Condition that checks if the AI can see the player within its detection range.
 */
public class CanSeePlayer extends LeafTask<AIBlackboard> {

    @Override
    public Status execute() {
        AIBlackboard blackboard = getObject();
        TransformComponent t = blackboard.entityManager.getComponent(blackboard.entity, TransformComponent.class);
        AIComponent ai = blackboard.entityManager.getComponent(blackboard.entity, AIComponent.class);
        
        if (t == null || ai == null) return Status.FAILED;

        List<Entity> players = blackboard.entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class);
        if (players.isEmpty()) return Status.FAILED;

        Entity player = players.get(0);
        TransformComponent pt = blackboard.entityManager.getComponent(player, TransformComponent.class);

        float dist = Vector2.dst(t.x, t.y, pt.x, pt.y);
        if (dist <= ai.detectRange) {
            blackboard.target = player;
            blackboard.lastSeenTargetTime = 0; // Reset "memory"
            // EngineLoggers.ENGINE.debug("Entity {} SEE PLAYER! Dist: {}", blackboard.entity.getId(), dist);
            return Status.SUCCEEDED;
        }

        return Status.FAILED;
    }

    @Override
    protected Task<AIBlackboard> copyTo(Task<AIBlackboard> task) {
        return task;
    }
}
