package pl.shooter.engine.ecs.systems;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.config.models.PhysicsConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.EntityRole;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.ColliderComponent;
import pl.shooter.engine.ecs.components.DamageRequest;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.ProjectileComponent;
import pl.shooter.engine.ecs.components.SpawnerComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.world.GameMap;

/**
 * Integration test for the full combat lifecycle.
 */
class CombatIntegrationTest {

    private EntityManager entityManager;
    private EventBus eventBus;
    private EntityFactory entityFactory;
    private ConfigService configService;
    private GameMap map;
    
    private DamageSystem damageSystem;
    private CollisionSystem collisionSystem;
    private MovementSystem movementSystem;
    private SpawningSystem spawningSystem;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager(); // Real manager
        eventBus = new EventBus(); // Real bus
        entityFactory = mock(EntityFactory.class);
        configService = mock(ConfigService.class);
        map = mock(GameMap.class);
        
        GameplayConfig gameplayConfig = new GameplayConfig();
        PhysicsConfig physicsConfig = new PhysicsConfig();
        EngineConfig engineConfig = new EngineConfig();
        
        when(configService.getGameplayConfig()).thenReturn(gameplayConfig);
        when(configService.getPhysicsConfig()).thenReturn(physicsConfig);
        when(configService.getEngineConfig()).thenReturn(engineConfig);
        when(map.isWalkable(anyFloat(), anyFloat())).thenReturn(true);
        when(map.isAreaWalkable(anyFloat(), anyFloat(), anyFloat())).thenCallRealMethod();

        damageSystem = new DamageSystem(entityManager, eventBus, entityFactory, gameplayConfig, configService);
        collisionSystem = new CollisionSystem(entityManager, eventBus, entityFactory, configService);
        collisionSystem.setMap(map);
        movementSystem = new MovementSystem(entityManager, map, configService, eventBus);
        spawningSystem = new SpawningSystem(entityManager, entityFactory, map, eventBus);
    }

    @Test
    void testFullCombatLifecycle() {
        // 1. SPAWN
        Entity spawnerEntity = entityManager.createEntity();
        SpawnerComponent spawner = new SpawnerComponent();
        spawner.type = SpawnerComponent.SpawnerType.POINT;
        spawner.interval = 0.1f;
        spawner.entityPool = Collections.singletonList("enemy.json");
        entityManager.addComponent(spawnerEntity, spawner);
        entityManager.addComponent(spawnerEntity, new TransformComponent(100, 100));

        Entity enemy = entityManager.createEntity();
        when(entityFactory.createEnemy(eq(EntityRole.ENEMY), anyString(), anyFloat(), anyFloat()))
                .thenReturn(enemy);
        
        // Populate enemy components
        entityManager.addComponent(enemy, new TransformComponent(100, 100));
        entityManager.addComponent(enemy, new VelocityComponent(0, 0));
        entityManager.addComponent(enemy, new ColliderComponent(20));
        entityManager.addComponent(enemy, new HealthComponent(50));
        entityManager.addComponent(enemy, new AIComponent());

        // Update Spawning -> enemy registered in spawner
        spawningSystem.update(1.0f);
        assertTrue(spawner.activeSpawnedEntities.contains(enemy.getId()));

        // 2. MOVE
        VelocityComponent ev = entityManager.getComponent(enemy, VelocityComponent.class);
        ev.vx = 100f;
        movementSystem.update(1.0f);
        TransformComponent et = entityManager.getComponent(enemy, TransformComponent.class);
        assertEquals(200f, et.x, 0.01f);

        // 3. PROJECTILE HIT
        Entity proj = entityManager.createEntity();
        ProjectileComponent pc = new ProjectileComponent();
        pc.damage = 60; // More than enemy HP
        pc.ownerId = 999; // Some other attacker
        entityManager.addComponent(proj, pc);
        entityManager.addComponent(proj, new TransformComponent(205, 100)); // Near enemy
        entityManager.addComponent(proj, new ColliderComponent(5));
        entityManager.addComponent(proj, new VelocityComponent(10, 0));

        // Update Collision -> Should trigger DamageRequest
        collisionSystem.update(0.016f);
        assertTrue(entityManager.hasComponent(enemy, DamageRequest.class));

        // 4. DAMAGE & DEATH
        damageSystem.update(0.016f);
        HealthComponent eh = entityManager.getComponent(enemy, HealthComponent.class);
        assertTrue(eh.isDead);
        
        // Death animation state set? (requires AnimationComponent)
        // System.out.println("Enemy is dead: " + eh.isDead);

        // 5. CLEANUP
        // Update spawning system to handle DeathEvent
        // Note: EventBus is real, so damageSystem.publish(DeathEvent) happened.
        assertTrue(spawner.activeSpawnedEntities.isEmpty(), "Spawner should have removed dead enemy from active list");
    }
}
