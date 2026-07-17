package pl.shooter.engine.ecs.systems;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.world.GameMap;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MovementSystemTest {

    private EntityManager entityManager;
    private GameMap map;
    private ConfigService configService;
    private EventBus eventBus;
    private MovementSystem movementSystem;

    @BeforeEach
    void setUp() {
        entityManager = mock(EntityManager.class);
        map = mock(GameMap.class);
        configService = mock(ConfigService.class);
        eventBus = mock(EventBus.class);
        movementSystem = new MovementSystem(entityManager, map, configService, eventBus);
        
        // Use real default implementation of isAreaWalkable (which calls isWalkable)
        when(map.isAreaWalkable(anyFloat(), anyFloat(), anyFloat())).thenCallRealMethod();
    }

    @Test
    void testBasicMovementNoObstacles() {
        Entity entity = new Entity(1);
        TransformComponent t = new TransformComponent(100, 100);
        VelocityComponent v = new VelocityComponent();
        v.vx = 100f;
        v.vy = 0f;

        when(entityManager.getEntitiesWithComponents(TransformComponent.class, VelocityComponent.class))
                .thenReturn(Collections.singletonList(entity));
        when(entityManager.getComponent(entity, TransformComponent.class)).thenReturn(t);
        when(entityManager.getComponent(entity, VelocityComponent.class)).thenReturn(v);
        when(entityManager.hasComponent(entity, ProjectileComponent.class)).thenReturn(false);
        
        // No walls
        when(map.isWalkable(anyFloat(), anyFloat())).thenReturn(true);

        // Update 1s -> should move 100 units right
        movementSystem.update(1.0f);
        
        assertEquals(200f, t.x, 0.01f);
        assertEquals(100f, t.y, 0.01f);
    }

    @Test
    void testWallSlidingXBlocked() {
        Entity entity = new Entity(1);
        TransformComponent t = new TransformComponent(100, 100);
        VelocityComponent v = new VelocityComponent();
        v.vx = 100f;
        v.vy = 100f;
        ColliderComponent c = new ColliderComponent(10);

        when(entityManager.getEntitiesWithComponents(TransformComponent.class, VelocityComponent.class))
                .thenReturn(Collections.singletonList(entity));
        when(entityManager.getComponent(entity, TransformComponent.class)).thenReturn(t);
        when(entityManager.getComponent(entity, VelocityComponent.class)).thenReturn(v);
        when(entityManager.getComponent(entity, ColliderComponent.class)).thenReturn(c);
        
        // Mock wall at x > 150
        when(map.isWalkable(anyFloat(), anyFloat())).thenAnswer(inv -> {
            float x = inv.getArgument(0);
            return x <= 150; // Wall starts at 150
        });

        // Update 1s. VX=100 would move to 200 (hits wall at 150-radius=140). VY=100 would move to 200 (free).
        movementSystem.update(1.0f);
        
        // Should move in X until it hits wall boundary (radius 10 means it stops at 140 or stays at 100 if fully blocked)
        // Current logic is simple: if (blocked) don't move at all for that axis.
        assertEquals(100f, t.x, 0.01f, "X should be blocked and not move");
        assertEquals(200f, t.y, 0.01f, "Y should slide freely");
    }

    @Test
    void testProjectileBouncing() {
        Entity proj = new Entity(1);
        TransformComponent t = new TransformComponent(100, 100);
        VelocityComponent v = new VelocityComponent();
        v.vx = 100f;
        v.vy = 0f;
        ProjectileComponent pc = new ProjectileComponent();
        pc.behavior = ProjectileComponent.Behavior.BOUNCING;
        pc.bounceDamping = 1.0f;
        pc.maxBounces = 3;

        when(entityManager.getEntitiesWithComponents(TransformComponent.class, VelocityComponent.class))
                .thenReturn(Collections.singletonList(proj));
        when(entityManager.getComponent(proj, TransformComponent.class)).thenReturn(t);
        when(entityManager.getComponent(proj, VelocityComponent.class)).thenReturn(v);
        when(entityManager.hasComponent(proj, ProjectileComponent.class)).thenReturn(true);
        when(entityManager.getComponent(proj, ProjectileComponent.class)).thenReturn(pc);
        
        // Wall at x=150
        when(map.isWalkable(anyFloat(), anyFloat())).thenAnswer(inv -> {
            float x = inv.getArgument(0);
            return x < 150;
        });

        // Update 1s. Proj would move to 200, but hits wall at 150.
        movementSystem.update(1.0f);
        
        // Should have bounced
        assertTrue(v.vx < 0, "Velocity should be reflected");
        assertEquals(-100f, v.vx, 0.01f);
        assertEquals(1, pc.bounceCount);
    }

    @Test
    void testProjectileFuseTimer() {
        Entity proj = new Entity(1);
        TransformComponent t = new TransformComponent(100, 100);
        VelocityComponent v = new VelocityComponent();
        ProjectileComponent pc = new ProjectileComponent();
        pc.fuseTimer = 2.0f;

        when(entityManager.getEntitiesWithComponents(TransformComponent.class, VelocityComponent.class))
                .thenReturn(Collections.singletonList(proj));
        when(entityManager.getComponent(proj, TransformComponent.class)).thenReturn(t);
        when(entityManager.getComponent(proj, VelocityComponent.class)).thenReturn(v);
        when(entityManager.hasComponent(proj, ProjectileComponent.class)).thenReturn(true);
        when(entityManager.getComponent(proj, ProjectileComponent.class)).thenReturn(pc);

        // Update 1s -> fuse should be 1s
        movementSystem.update(1.0f);
        assertFalse(pc.hasImpacted);
        assertEquals(1.0f, pc.fuseTimer, 0.01f);

        // Update another 1.1s -> fuse expires
        movementSystem.update(1.1f);
        assertTrue(pc.hasImpacted);
        verify(entityManager).addComponent(eq(proj), any(DamageRequest.class));
    }
}
