package pl.shooter.engine.ai.btree;

import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.badlogic.gdx.ai.steer.behaviors.Seek;
import com.badlogic.gdx.ai.steer.behaviors.Flee;
import pl.shooter.engine.ai.btree.actions.KiteAction;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.events.EventBus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KiteActionTest {

    private EntityManager entityManager;
    private EventBus eventBus;
    private GlobalBlackboard globalBlackboard;
    private Entity aiEntity;
    private AIBlackboard blackboard;

    @BeforeEach
    void setUp() {
        entityManager = mock(EntityManager.class);
        eventBus = mock(EventBus.class);
        globalBlackboard = GlobalBlackboard.getInstance();
        aiEntity = new Entity(1);
        blackboard = new AIBlackboard(aiEntity, entityManager, eventBus, globalBlackboard);
    }

    private void initTask(Task<AIBlackboard> task) {
        BehaviorTree<AIBlackboard> tree = new BehaviorTree<>(task, blackboard);
        task.setControl(tree);
    }

    @Test
    void testKiteActionBehavior() {
        KiteAction action = new KiteAction();
        action.minRange = 200f;
        action.maxRange = 400f;
        action.speedMultiplier = 1.0f;
        initTask(action);

        // Target (Player) at (0, 0)
        Entity player = new Entity(2);
        blackboard.target = player;
        TransformComponent pt = new TransformComponent(0, 0);
        when(entityManager.getComponent(player, TransformComponent.class)).thenReturn(pt);

        // My pos (AI) initially at (500, 0) - Too far
        TransformComponent myTrans = new TransformComponent(500, 0);
        SteeringComponent steering = new SteeringComponent();
        VelocityComponent velocity = new VelocityComponent();
        velocity.baseSpeed = 100f;
        
        when(entityManager.getComponent(aiEntity, TransformComponent.class)).thenReturn(myTrans);
        when(entityManager.getComponent(aiEntity, SteeringComponent.class)).thenReturn(steering);
        when(entityManager.getComponent(aiEntity, VelocityComponent.class)).thenReturn(velocity);

        // Case 1: Too far (500 > 400) -> Seek
        assertEquals(com.badlogic.gdx.ai.btree.Task.Status.RUNNING, action.execute());
        assertTrue(steering.behavior instanceof Seek, "AI should be seeking target when too far");
        assertEquals(100f, steering.maxLinearSpeed);

        // Case 2: Too close (100 < 200) -> Flee
        myTrans.x = 100f;
        assertEquals(com.badlogic.gdx.ai.btree.Task.Status.RUNNING, action.execute());
        assertTrue(steering.behavior instanceof Flee, "AI should be fleeing from target when too close");

        // Case 3: Sweet spot (300 in [200, 400]) -> Stop
        myTrans.x = 300f;
        assertEquals(com.badlogic.gdx.ai.btree.Task.Status.SUCCEEDED, action.execute());
        assertNull(steering.behavior, "AI should stop moving when in sweet spot");
    }
}
