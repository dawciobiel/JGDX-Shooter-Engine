package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.config.models.PhysicsConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.world.GameMap;
import pl.shooter.engine.events.HitNotificationEvent;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.AdditionalMatchers.lt;
import static org.mockito.AdditionalMatchers.gt;

class CollisionSystemTest {

    private EntityManager entityManager;
    private EventBus eventBus;
    private EntityFactory entityFactory;
    private ConfigService configService;
    private GameplayConfig gameplayConfig;
    private PhysicsConfig physicsConfig;
    private CollisionSystem collisionSystem;

    @BeforeEach
    void setUp() {
        entityManager = mock(EntityManager.class);
        eventBus = mock(EventBus.class);
        entityFactory = mock(EntityFactory.class);
        configService = mock(ConfigService.class);
        gameplayConfig = new GameplayConfig();
        physicsConfig = new PhysicsConfig();
        
        when(configService.getGameplayConfig()).thenReturn(gameplayConfig);
        when(configService.getPhysicsConfig()).thenReturn(physicsConfig);
        
        collisionSystem = new CollisionSystem(entityManager, eventBus, entityFactory, configService);
    }

    @Test
    void testResolveOverlapTwoDynamicEntities() {
        Entity e1 = new Entity(1);
        Entity e2 = new Entity(2);

        TransformComponent t1 = new TransformComponent(100, 100);
        ColliderComponent c1 = new ColliderComponent(20);
        TransformComponent t2 = new TransformComponent(110, 100);
        ColliderComponent c2 = new ColliderComponent(20);

        when(entityManager.getEntitiesWithComponents(TransformComponent.class, ColliderComponent.class))
                .thenReturn(Arrays.asList(e1, e2));
        when(entityManager.isValid(e1)).thenReturn(true);
        when(entityManager.isValid(e2)).thenReturn(true);
        
        when(entityManager.getComponent(e1, TransformComponent.class)).thenReturn(t1);
        when(entityManager.getComponent(e1, ColliderComponent.class)).thenReturn(c1);
        when(entityManager.getComponent(e2, TransformComponent.class)).thenReturn(t2);
        when(entityManager.getComponent(e2, ColliderComponent.class)).thenReturn(c2);

        // Run update
        collisionSystem.update(0.016f);

        // They overlap by 30 units (minDist=40, dist=10).
        // Should be pushed apart by 15 units each.
        // t1 should be at 100 - 15 = 85
        // t2 should be at 110 + 15 = 125
        assertEquals(85f, t1.x, 0.01f);
        assertEquals(125f, t2.x, 0.01f);
    }

    @Test
    void testResolveOverlapStaticAndDynamicEntity() {
        Entity staticEntity = new Entity(1);
        Entity dynamicEntity = new Entity(2);

        TransformComponent tStatic = new TransformComponent(100, 100);
        ColliderComponent cStatic = new ColliderComponent(20);
        TransformComponent tDynamic = new TransformComponent(110, 100);
        ColliderComponent cDynamic = new ColliderComponent(20);

        when(entityManager.getEntitiesWithComponents(TransformComponent.class, ColliderComponent.class))
                .thenReturn(Arrays.asList(staticEntity, dynamicEntity));
        when(entityManager.isValid(staticEntity)).thenReturn(true);
        when(entityManager.isValid(dynamicEntity)).thenReturn(true);
        
        when(entityManager.getComponent(staticEntity, TransformComponent.class)).thenReturn(tStatic);
        when(entityManager.getComponent(staticEntity, ColliderComponent.class)).thenReturn(cStatic);
        when(entityManager.hasComponent(staticEntity, ObstacleComponent.class)).thenReturn(true);
        
        when(entityManager.getComponent(dynamicEntity, TransformComponent.class)).thenReturn(tDynamic);
        when(entityManager.getComponent(dynamicEntity, ColliderComponent.class)).thenReturn(cDynamic);
        when(entityManager.hasComponent(dynamicEntity, ObstacleComponent.class)).thenReturn(false);

        // Run update
        collisionSystem.update(0.016f);

        // Overlap 30 units. Static doesn't move. Dynamic moves 30 units.
        // tStatic stays at 100
        // tDynamic should be at 110 + 30 = 140
        assertEquals(100f, tStatic.x, 0.01f);
        assertEquals(140f, tDynamic.x, 0.01f);
    }

    @Test
    void testProjectileFriendlyFireOff() {
        Entity projectile = new Entity(1);
        Entity ally = new Entity(2);
        Entity attacker = new Entity(99);

        ProjectileComponent pc = new ProjectileComponent();
        pc.damage = 10;
        pc.ownerId = 99;
        
        when(entityManager.getEntitiesWithComponents(TransformComponent.class, ColliderComponent.class))
                .thenReturn(Arrays.asList(projectile, ally));
        when(entityManager.isValid(any())).thenReturn(true);
        
        when(entityManager.getComponent(projectile, ProjectileComponent.class)).thenReturn(pc);
        when(entityManager.hasComponent(projectile, ProjectileComponent.class)).thenReturn(true);
        when(entityManager.getComponent(projectile, TransformComponent.class)).thenReturn(new TransformComponent(100, 100));
        when(entityManager.getComponent(projectile, ColliderComponent.class)).thenReturn(new ColliderComponent(5));
        
        when(entityManager.getComponent(ally, TransformComponent.class)).thenReturn(new TransformComponent(102, 100));
        when(entityManager.getComponent(ally, ColliderComponent.class)).thenReturn(new ColliderComponent(20));
        
        // Attacker and Ally are both AI -> Friendly
        when(entityManager.getEntityById(99)).thenReturn(attacker);
        when(entityManager.hasComponent(attacker, AIComponent.class)).thenReturn(true);
        when(entityManager.hasComponent(ally, AIComponent.class)).thenReturn(true);
        
        gameplayConfig.friendlyFire = false;

        collisionSystem.update(0.016f);

        // Should NOT deal damage to ally
        verify(entityManager, never()).addComponent(eq(ally), any(DamageRequest.class));
        // Projectile should still be destroyed (hit an entity)
        verify(entityManager).addComponent(eq(projectile), argThat(dr -> ((DamageRequest)dr).damage == DamageSystem.FATAL_DAMAGE));
    }

    @Test
    void testProjectileWallCollision() {
        Entity projectile = new Entity(1);
        TransformComponent t = new TransformComponent(100, 100);
        
        when(entityManager.getEntitiesWithComponents(TransformComponent.class, ColliderComponent.class))
                .thenReturn(Arrays.asList(projectile));
        when(entityManager.isValid(projectile)).thenReturn(true);
        when(entityManager.hasComponent(projectile, ProjectileComponent.class)).thenReturn(true);
        when(entityManager.getComponent(projectile, TransformComponent.class)).thenReturn(t);
        
        GameMap map = mock(GameMap.class);
        when(map.isWalkable(100, 100)).thenReturn(false);
        collisionSystem.setMap(map);

        collisionSystem.update(0.016f);

        // Verify bullet hole created
        verify(entityFactory).createBulletHoleDecal(100, 100);
        // Verify projectile killed
        verify(entityManager).addComponent(eq(projectile), argThat(dr -> ((DamageRequest)dr).damage == DamageSystem.FATAL_DAMAGE));
    }

    @Test
    void testResolveOverlapWithWallBlockingOneEntity() {
        Entity e1 = new Entity(1);
        Entity e2 = new Entity(2);

        TransformComponent t1 = new TransformComponent(100, 100); // Near wall at 90
        ColliderComponent c1 = new ColliderComponent(20);
        TransformComponent t2 = new TransformComponent(110, 100);
        ColliderComponent c2 = new ColliderComponent(20);

        when(entityManager.getEntitiesWithComponents(TransformComponent.class, ColliderComponent.class))
                .thenReturn(Arrays.asList(e1, e2));
        when(entityManager.isValid(any())).thenReturn(true);
        
        when(entityManager.getComponent(e1, TransformComponent.class)).thenReturn(t1);
        when(entityManager.getComponent(e1, ColliderComponent.class)).thenReturn(c1);
        when(entityManager.getComponent(e2, TransformComponent.class)).thenReturn(t2);
        when(entityManager.getComponent(e2, ColliderComponent.class)).thenReturn(c2);

        GameMap mapMock = mock(GameMap.class);
        // e1 is blocked if moved left (100 - push)
        when(mapMock.isAreaWalkable(lt(100f), eq(100f), eq(20f))).thenReturn(false);
        // e2 is free to move right
        when(mapMock.isAreaWalkable(gt(110f), eq(100f), eq(20f))).thenReturn(true);
        
        collisionSystem.setMap(mapMock);

        collisionSystem.update(0.016f);

        // Overlap is 30. e1 is blocked, so e2 should be pushed by full 30 units.
        // t1 stays at 100
        // t2 should be at 110 + 30 = 140
        assertEquals(100f, t1.x, 0.01f, "e1 should not be pushed into the wall");
        assertEquals(140f, t2.x, 0.01f, "e2 should take the full push");
    }
}
