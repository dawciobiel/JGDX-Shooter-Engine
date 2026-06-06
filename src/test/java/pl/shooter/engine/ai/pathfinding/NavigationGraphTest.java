package pl.shooter.engine.ai.pathfinding;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.world.GameMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NavigationGraphTest {

    private GameMap map;
    private EntityManager entityManager;
    private NavigationGraph graph;
    private final int tileSize = 32;

    @BeforeEach
    void setUp() {
        map = mock(GameMap.class);
        entityManager = mock(EntityManager.class);
        // Default to walkable
        when(map.isWalkable(anyFloat(), anyFloat())).thenReturn(true);
        when(map.getSpeedMultiplier(anyFloat(), anyFloat())).thenReturn(1.0f);
        
        graph = new NavigationGraph(map);
    }

    @Test
    void testGetNodeAt() {
        graph.update(100, 100, null);
        
        Node node = graph.getNodeAt(100, 100);
        assertNotNull(node);
        assertEquals(3, node.x); // floor(100/32)
        assertEquals(3, node.y);
    }

    @Test
    void testUpdatePopulatesNodes() {
        // Mock a 3x3 walkable area around (32, 32) -> indices (1,1)
        // Range is 45, so it's a huge area, but we only care about nodes being created.
        graph.update(32, 32, null);
        
        assertTrue(graph.getNodeCount() > 0);
        assertNotNull(graph.getNodeAt(32, 32));
        assertNotNull(graph.getNodeAt(0, 0));
        assertNotNull(graph.getNodeAt(64, 64));
    }

    @Test
    void testConnections() {
        graph.update(32, 32, null);
        Node center = graph.getNodeAt(32, 32);
        assertNotNull(center);
        
        // Cardinal neighbors: (0,1), (1,0), (2,1), (1,2)
        // Diagonal neighbors: (0,0), (2,0), (0,2), (2,2)
        // Total should be 8 connections if all neighbors are walkable
        assertEquals(8, center.getConnections().size);
    }

    @Test
    void testDiagonalConnectionRequiresCardinalNeighbors() {
        // (1,1) to (2,2) diagonal
        // Requires (2,1) and (1,2) to be walkable.
        
        // We need to control isWalkable precisely.
        // Node coordinates for grid (1,1) is world (48, 48) with offset 16.
        // Node (2,2) is (80, 80).
        // Side1 (2,1) is (80, 48).
        // Side2 (1,2) is (48, 80).
        
        when(map.isWalkable(anyFloat(), anyFloat())).thenAnswer(invocation -> {
            float x = invocation.getArgument(0);
            float y = invocation.getArgument(1);
            int gx = (int) Math.floor(x / tileSize);
            int gy = (int) Math.floor(y / tileSize);
            
            // Block one side neighbor of (1,1) -> (2,1)
            if (gx == 2 && gy == 1) return false;
            return true;
        });

        graph.update(48, 48, null);
        Node center = graph.getNodeAt(48, 48);
        Node targetDiag = graph.getNodeAt(80, 80);
        
        assertNotNull(center);
        assertNotNull(targetDiag);
        
        // Check if there is a connection from center to targetDiag
        boolean connected = false;
        for (var conn : center.getConnections()) {
            if (conn.getToNode().equals(targetDiag)) {
                connected = true;
                break;
            }
        }
        assertFalse(connected, "Diagonal connection should be blocked if side neighbor is not walkable");
    }
}
