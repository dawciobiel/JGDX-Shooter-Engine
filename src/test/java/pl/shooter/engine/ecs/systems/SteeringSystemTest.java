package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.ai.steer.SteeringAcceleration;
import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SteeringSystemTest {

    private EntityManager entityManager;
    private SteeringSystem steeringSystem;

    @BeforeEach
    void setUp() {
        entityManager = mock(EntityManager.class);
        steeringSystem = new SteeringSystem(entityManager);
    }

    @Test
    void testSteeringIntegration() {
        Entity entity = new Entity(1);
        SteeringComponent sc = new SteeringComponent();
        sc.maxLinearSpeed = 100f;
        
        // Mock behavior to return constant acceleration
        sc.behavior = mock(com.badlogic.gdx.ai.steer.SteeringBehavior.class);
        doAnswer(invocation -> {
            SteeringAcceleration<Vector2> output = invocation.getArgument(0);
            output.linear.set(100f, 0f); // Accelerate right
            return output;
        }).when(sc.behavior).calculateSteering(any());

        VelocityComponent vc = new VelocityComponent();
        TransformComponent tc = new TransformComponent(0, 0);

        when(entityManager.getEntitiesWithComponents(SteeringComponent.class, VelocityComponent.class, TransformComponent.class))
                .thenReturn(Collections.singletonList(entity));
        when(entityManager.getComponent(entity, SteeringComponent.class)).thenReturn(sc);
        when(entityManager.getComponent(entity, VelocityComponent.class)).thenReturn(vc);
        when(entityManager.getComponent(entity, TransformComponent.class)).thenReturn(tc);

        // Update 1s -> velocity should be 100
        steeringSystem.update(1.0f);
        assertEquals(100f, vc.vx, 0.01f);
        assertEquals(0f, vc.vy, 0.01f);
    }

    @Test
    void testSpeedCapping() {
        Entity entity = new Entity(1);
        SteeringComponent sc = new SteeringComponent();
        sc.maxLinearSpeed = 50f;
        
        sc.behavior = mock(com.badlogic.gdx.ai.steer.SteeringBehavior.class);
        doAnswer(invocation -> {
            SteeringAcceleration<Vector2> output = invocation.getArgument(0);
            output.linear.set(1000f, 0f); // High acceleration
            return output;
        }).when(sc.behavior).calculateSteering(any());

        VelocityComponent vc = new VelocityComponent();
        TransformComponent tc = new TransformComponent(0, 0);

        when(entityManager.getEntitiesWithComponents(SteeringComponent.class, VelocityComponent.class, TransformComponent.class))
                .thenReturn(Collections.singletonList(entity));
        when(entityManager.getComponent(entity, SteeringComponent.class)).thenReturn(sc);
        when(entityManager.getComponent(entity, VelocityComponent.class)).thenReturn(vc);
        when(entityManager.getComponent(entity, TransformComponent.class)).thenReturn(tc);

        steeringSystem.update(1.0f);
        assertEquals(50f, vc.vx, 0.01f, "Velocity should be capped at maxLinearSpeed");
    }
}
