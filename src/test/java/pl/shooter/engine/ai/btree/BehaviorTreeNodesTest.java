package pl.shooter.engine.ai.btree;

import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.badlogic.gdx.ai.steer.behaviors.Seek;
import pl.shooter.engine.ai.btree.actions.AlertAlliesAction;
import pl.shooter.engine.ai.btree.actions.InvestigateAction;
import pl.shooter.engine.ai.btree.actions.DodgeAction;
import pl.shooter.engine.ai.btree.conditions.IsHealthLow;
import pl.shooter.engine.ai.btree.conditions.IsWithinRange;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.ecs.components.ai.BehaviorTreeComponent;
import pl.shooter.engine.events.EventBus;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BehaviorTreeNodesTest {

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
    void testIsHealthLowCondition() {
        IsHealthLow condition = new IsHealthLow();
        condition.threshold = 30f;
        initTask(condition);

        HealthComponent health = new HealthComponent(100f);
        when(entityManager.getComponent(aiEntity, HealthComponent.class)).thenReturn(health);

        // Case 1: High health
        assertEquals(com.badlogic.gdx.ai.btree.Task.Status.FAILED, condition.execute());

        // Case 2: Low health
        health.hp = 20f;
        assertEquals(com.badlogic.gdx.ai.btree.Task.Status.SUCCEEDED, condition.execute());
    }

    @Test
    void testIsWithinRangeCondition() {
        IsWithinRange condition = new IsWithinRange();
        condition.min = 100f;
        condition.max = 200f;
        initTask(condition);

        Entity target = new Entity(2);
        blackboard.target = target;

        TransformComponent t1 = new TransformComponent(0, 0);
        TransformComponent t2 = new TransformComponent(150, 0);

        when(entityManager.getComponent(aiEntity, TransformComponent.class)).thenReturn(t1);
        when(entityManager.getComponent(target, TransformComponent.class)).thenReturn(t2);

        // Case 1: In range
        assertEquals(com.badlogic.gdx.ai.btree.Task.Status.SUCCEEDED, condition.execute());

        // Case 2: Too close
        t2.x = 50f;
        assertEquals(com.badlogic.gdx.ai.btree.Task.Status.FAILED, condition.execute());

        // Case 3: Too far
        t2.x = 300f;
        assertEquals(com.badlogic.gdx.ai.btree.Task.Status.FAILED, condition.execute());
    }

    @Test
    void testAlertAlliesAction() {
        AlertAlliesAction action = new AlertAlliesAction();
        action.range = 500f;
        initTask(action);

        // Target (Player) at (1000, 1000)
        Entity player = new Entity(2);
        blackboard.target = player;
        TransformComponent pt = new TransformComponent(1000, 1000);
        when(entityManager.getComponent(player, TransformComponent.class)).thenReturn(pt);

        // My pos
        TransformComponent myTrans = new TransformComponent(0, 0);
        when(entityManager.getComponent(aiEntity, TransformComponent.class)).thenReturn(myTrans);

        // Ally 1 (Close)
        Entity ally1 = new Entity(3);
        TransformComponent at1 = new TransformComponent(100, 0);
        BehaviorTreeComponent btc1 = new BehaviorTreeComponent(java.util.Collections.singletonList("ai/test.tree"));
        AIBlackboard ally1Blackboard = new AIBlackboard(ally1, entityManager, eventBus, globalBlackboard);
        btc1.tree = new BehaviorTree<>(null, ally1Blackboard);

        // Ally 2 (Far)
        Entity ally2 = new Entity(4);
        TransformComponent at2 = new TransformComponent(1000, 0);
        BehaviorTreeComponent btc2 = new BehaviorTreeComponent(java.util.Collections.singletonList("ai/test.tree"));

        when(entityManager.getEntitiesWithComponents(BehaviorTreeComponent.class, TransformComponent.class))
                .thenReturn(Arrays.asList(aiEntity, ally1, ally2));
        
        when(entityManager.getComponent(ally1, TransformComponent.class)).thenReturn(at1);
        when(entityManager.getComponent(ally1, BehaviorTreeComponent.class)).thenReturn(btc1);
        
        when(entityManager.getComponent(ally2, TransformComponent.class)).thenReturn(at2);
        when(entityManager.getComponent(ally2, BehaviorTreeComponent.class)).thenReturn(btc2);

        assertEquals(com.badlogic.gdx.ai.btree.Task.Status.SUCCEEDED, action.execute());

        // Check if ally1 was alerted
        assertNotNull(ally1Blackboard.investigationPos);
        assertEquals(1000f, ally1Blackboard.investigationPos.x);
        assertEquals(1000f, ally1Blackboard.investigationPos.y);
    }

    @Test
    void testInvestigateAction() {
        InvestigateAction action = new InvestigateAction();
        action.speed = 100f;
        action.arrivalTolerance = 10f;
        initTask(action);

        blackboard.investigationPos = new Vector2(500, 500);

        TransformComponent myTrans = new TransformComponent(0, 0);
        SteeringComponent steering = new SteeringComponent();
        
        when(entityManager.getComponent(aiEntity, TransformComponent.class)).thenReturn(myTrans);
        when(entityManager.getComponent(aiEntity, SteeringComponent.class)).thenReturn(steering);

        // Case 1: Start investigating
        assertEquals(com.badlogic.gdx.ai.btree.Task.Status.RUNNING, action.execute());
        assertEquals(100f, steering.maxLinearSpeed);
        assertNotNull(steering.behavior);
        assertTrue(steering.behavior instanceof com.badlogic.gdx.ai.steer.behaviors.Arrive);

        // Case 2: Arrived
        myTrans.x = 495f;
        myTrans.y = 495f;
        assertEquals(com.badlogic.gdx.ai.btree.Task.Status.SUCCEEDED, action.execute());
        assertNull(blackboard.investigationPos, "Investigation position should be cleared upon arrival");
    }

    @Test
    void testDodgeAction() {
        DodgeAction action = new DodgeAction();
        action.strafeDistance = 100f;
        action.changeDirectionInterval = 1.0f;
        action.speedMultiplier = 1.2f;
        action.preferredRange = 200f;
        initTask(action);

        // Target (Player) at (0, 0)
        Entity player = new Entity(2);
        blackboard.target = player;
        TransformComponent pt = new TransformComponent(0, 0);
        when(entityManager.getComponent(player, TransformComponent.class)).thenReturn(pt);

        // My pos (AI) at (200, 0) - exactly at preferredRange
        TransformComponent myTrans = new TransformComponent(200, 0);
        SteeringComponent steering = new SteeringComponent();
        VelocityComponent velocity = new VelocityComponent();
        velocity.baseSpeed = 100f;
        
        when(entityManager.getComponent(aiEntity, TransformComponent.class)).thenReturn(myTrans);
        when(entityManager.getComponent(aiEntity, SteeringComponent.class)).thenReturn(steering);
        when(entityManager.getComponent(aiEntity, VelocityComponent.class)).thenReturn(velocity);

        // Execute first step
        assertEquals(com.badlogic.gdx.ai.btree.Task.Status.SUCCEEDED, action.execute());
        
        // Linear speed should be updated (100 * 1.2 = 120 - use delta for float precision)
        assertEquals(120f, steering.maxLinearSpeed, 0.01f);
        
        // Steering behavior should be set to Seek
        assertNotNull(steering.behavior);
        assertTrue(steering.behavior instanceof Seek);
        
        // Target of Seek should be perpendicular to player (0,0) -> AI (200,0)
        // Player to AI is (200, 0) -> norm is (1, 0) -> perp is (0, 1) or (0, -1).
        // For direction = 1 (initially):
        // targetPos = player_pos + norm * preferredRange + perp * strafeDistance * direction
        // targetPos = (0, 0) + (1, 0) * 200 + (0, 1) * 100 * 1 = (200, 100)
        Vector2 targetPos = ((Seek<Vector2>)steering.behavior).getTarget().getPosition();
        assertEquals(200f, targetPos.x, 0.01f);
        assertEquals(100f, targetPos.y, 0.01f);
    }
}
