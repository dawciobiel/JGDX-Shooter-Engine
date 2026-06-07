package pl.shooter.engine.ecs.systems;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.world.GameMap;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PathfindingSystemTest {

    private EntityManager entityManager;
    private GameMap map;
    private PathfindingSystem pathfindingSystem;

    @BeforeEach
    void setUp() {
        entityManager = mock(EntityManager.class);
        map = mock(GameMap.class);
        // Default to walkable
        when(map.isWalkable(anyFloat(), anyFloat())).thenReturn(true);
        when(map.getSpeedMultiplier(anyFloat(), anyFloat())).thenReturn(1.0f);
        
        pathfindingSystem = new PathfindingSystem(entityManager, map, null);
    }

    @Test
    void testPathCalculation() {
        Entity player = new Entity(1);
        TransformComponent pt = new TransformComponent(0, 0);
        
        Entity enemy = new Entity(2);
        TransformComponent et = new TransformComponent(100, 100);
        AIComponent ai = new AIComponent();
        // Force immediate recalculation
        ai.pathfindingTimer = AIComponent.PATHFINDING_RECALC_INTERVAL;

        when(entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class))
                .thenReturn(Collections.singletonList(player));
        when(entityManager.getComponent(player, TransformComponent.class)).thenReturn(pt);
        when(entityManager.hasComponent(player, PlayerComponent.class)).thenReturn(true);

        when(entityManager.getEntitiesWithComponents(AIComponent.class, TransformComponent.class))
                .thenReturn(Collections.singletonList(enemy));
        when(entityManager.getComponent(enemy, AIComponent.class)).thenReturn(ai);
        when(entityManager.getComponent(enemy, TransformComponent.class)).thenReturn(et);
        
        // Mock obstacles to be empty
        when(entityManager.getEntitiesWithComponents(ObstacleComponent.class))
                .thenReturn(Collections.emptyList());

        // Update pathfinding
        pathfindingSystem.update(0.016f);

        assertTrue(ai.currentPath.getCount() > 0, "AI should have a calculated path to player");
        assertTrue(ai.pathUpdated);
        
        // The first node should be near enemy, last node near player
        // pt is at (0,0), et is at (100,100)
        // Nodes are created on a grid (32x32 tiles)
    }

    @Test
    void testAvoidanceOfObstacles() {
        // PT at (0,0), ET at (64, 0).
        // Obstacle at (32, 0).
        
        Entity player = new Entity(1);
        TransformComponent pt = new TransformComponent(16, 16); // Tile (0,0) center
        
        Entity enemy = new Entity(2);
        TransformComponent et = new TransformComponent(80, 16); // Tile (2,0) center
        AIComponent ai = new AIComponent();
        ai.pathfindingTimer = AIComponent.PATHFINDING_RECALC_INTERVAL;

        when(entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class))
                .thenReturn(Collections.singletonList(player));
        when(entityManager.getComponent(player, TransformComponent.class)).thenReturn(pt);
        when(entityManager.hasComponent(player, PlayerComponent.class)).thenReturn(true);

        when(entityManager.getEntitiesWithComponents(AIComponent.class, TransformComponent.class))
                .thenReturn(Collections.singletonList(enemy));
        when(entityManager.getComponent(enemy, AIComponent.class)).thenReturn(ai);
        when(entityManager.getComponent(enemy, TransformComponent.class)).thenReturn(et);

        // Map behavior: block tile (1,0) -> world x in [32, 64], y in [0, 32]
        when(map.isWalkable(anyFloat(), anyFloat())).thenAnswer(inv -> {
            float x = inv.getArgument(0);
            float y = inv.getArgument(1);
            if (x >= 32 && x < 64 && y >= 0 && y < 32) return false;
            return true;
        });
        
        when(entityManager.getEntitiesWithComponents(ObstacleComponent.class))
                .thenReturn(Collections.emptyList());

        pathfindingSystem.update(0.016f);

        assertTrue(ai.currentPath.getCount() > 0);
        // Verify that tile (1,0) is NOT in the path
        for (var node : ai.currentPath) {
            assertFalse(node.x == 1 && node.y == 0, "Path should not go through blocked tile");
        }
    }
}
