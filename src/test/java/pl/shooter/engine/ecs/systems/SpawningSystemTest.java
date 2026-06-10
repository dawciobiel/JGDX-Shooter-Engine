package pl.shooter.engine.ecs.systems;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.EntityRole;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.world.GameMap;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpawningSystemTest {

    private EntityManager entityManager;
    private EntityFactory entityFactory;
    private GameMap map;
    private EventBus eventBus;
    private SpawningSystem spawningSystem;

    @BeforeEach
    void setUp() {
        entityManager = mock(EntityManager.class);
        entityFactory = mock(EntityFactory.class);
        map = mock(GameMap.class);
        eventBus = mock(EventBus.class);
        pl.shooter.engine.ai.btree.GlobalBlackboard globalBlackboard = mock(pl.shooter.engine.ai.btree.GlobalBlackboard.class);
        spawningSystem = new SpawningSystem(entityManager, entityFactory, map, eventBus, globalBlackboard);
    }

    @Test
    void testSpawnerSpawnsWithinInterval() {
        Entity spawnerEntity = new Entity(1);
        SpawnerComponent spawner = new SpawnerComponent();
        spawner.type = SpawnerComponent.SpawnerType.POINT;
        spawner.interval = 1.0f;
        spawner.entityPool = Collections.singletonList("test_prefab.json");
        spawner.maxActive = 5;
        spawner.active = true;
        
        TransformComponent t = new TransformComponent(100, 100);

        when(entityManager.getEntitiesWithComponents(SpawnerComponent.class, TransformComponent.class))
                .thenReturn(Collections.singletonList(spawnerEntity));
        when(entityManager.getComponent(spawnerEntity, SpawnerComponent.class)).thenReturn(spawner);
        when(entityManager.getComponent(spawnerEntity, TransformComponent.class)).thenReturn(t);
        
        // Player at wave 0
        when(entityManager.getEntitiesWithComponents(PlayerComponent.class, ScoreComponent.class))
                .thenReturn(Collections.emptyList());

        // Update 0.5s -> should not spawn
        spawningSystem.update(0.5f);
        verify(entityFactory, never()).createEnemy(any(), anyString(), anyFloat(), anyFloat());
        assertEquals(0.5f, spawner.timer);

        // Update another 0.6s -> total 1.1s -> should spawn
        Entity spawned = new Entity(100);
        when(entityFactory.createEnemy(eq(EntityRole.ENEMY), eq("test_prefab.json"), eq(100f), eq(100f)))
                .thenReturn(spawned);
        
        spawningSystem.update(0.6f);
        verify(entityFactory).createEnemy(eq(EntityRole.ENEMY), eq("test_prefab.json"), eq(100f), eq(100f));
        assertEquals(0f, spawner.timer);
        assertEquals(1, spawner.activeSpawnedEntities.size());
        assertTrue(spawner.activeSpawnedEntities.contains(100));
    }

    @Test
    void testSpawnerRespectsMaxActive() {
        Entity spawnerEntity = new Entity(1);
        SpawnerComponent spawner = new SpawnerComponent();
        spawner.type = SpawnerComponent.SpawnerType.POINT;
        spawner.interval = 1.0f;
        spawner.entityPool = Collections.singletonList("test_prefab.json");
        spawner.maxActive = 1;
        spawner.active = true;
        spawner.activeSpawnedEntities.add(99); // Already one active
        
        TransformComponent t = new TransformComponent(100, 100);

        when(entityManager.getEntitiesWithComponents(SpawnerComponent.class, TransformComponent.class))
                .thenReturn(Collections.singletonList(spawnerEntity));
        when(entityManager.getComponent(spawnerEntity, SpawnerComponent.class)).thenReturn(spawner);
        when(entityManager.getComponent(spawnerEntity, TransformComponent.class)).thenReturn(t);
        when(entityManager.getEntityById(99)).thenReturn(new Entity(99));

        // Update 1.5s -> interval reached but maxActive hit
        spawningSystem.update(1.5f);
        verify(entityFactory, never()).createEnemy(any(), anyString(), anyFloat(), anyFloat());
    }

    @Test
    void testSpawnerHandlesDeathEvent() {
        Entity spawnerEntity = new Entity(1);
        SpawnerComponent spawner = new SpawnerComponent();
        spawner.activeSpawnedEntities.add(100);
        
        when(entityManager.getEntitiesWithComponents(SpawnerComponent.class))
                .thenReturn(Collections.singletonList(spawnerEntity));
        when(entityManager.getComponent(spawnerEntity, SpawnerComponent.class)).thenReturn(spawner);

        // Capture the death event callback
        ArgumentCaptor<pl.shooter.engine.events.EventHandler> handlerCaptor = ArgumentCaptor.forClass(pl.shooter.engine.events.EventHandler.class);
        verify(eventBus).subscribe(eq(DeathEvent.class), handlerCaptor.capture());
        
        // Trigger the callback manually
        DeathEvent deathEvent = new DeathEvent(new Entity(100), 1);
        handlerCaptor.getValue().handle(deathEvent);

        assertTrue(spawner.activeSpawnedEntities.isEmpty());
    }
}
