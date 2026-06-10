package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;
import java.util.ArrayList;
import java.util.List;

/**
 * Component that marks an entity as a source for spawning new entities (usually enemies).
 */
public class SpawnerComponent implements Component {
    
    public enum SpawnerType {
        POINT,              // Spawn at exact location
        REGION,             // Spawn randomly within a rectangle area
        RANDOM_NEAR_PLAYER  // Spawn randomly around the player
    }

    public SpawnerType type = SpawnerType.POINT;
    
    /** Pool of entity prefabs to choose from when spawning */
    public List<String> entityPool = new ArrayList<>();
    
    /** Time between spawns in seconds */
    public float interval = 5.0f;
    
    /** Current timer value */
    public float timer = 0.0f;
    
    /** Maximum number of entities from this spawner that can be active simultaneously */
    public int maxActive = 5;
    
    /** Total number of entities this spawner can produce before becoming inactive (-1 for infinite) */
    public int totalToSpawn = -1;
    
    /** Counter for total spawned entities */
    public int spawnedCount = 0;
    
    /** Width of the spawn region (for REGION type) */
    public float width = 0;
    
    /** Height of the spawn region (for REGION type) */
    public float height = 0;
    
    /** Minimum distance from player for RANDOM_NEAR_PLAYER type */
    public float minRadius = 400.0f;
    
    /** Maximum distance from player for RANDOM_NEAR_PLAYER type */
    public float maxRadius = 800.0f;
    
    /** Whether the spawner is currently active */
    public boolean active = true;
    
    /** Minimum wave number required for this spawner to be active */
    public int minWave = 0;

    /** If true, the spawner will only start when an enemy spots the player (via Blackboard signal) */
    public boolean requiresSighting = false;

    /** IDs of entities currently spawned by this spawner and still active */
    public List<Integer> activeSpawnedEntities = new ArrayList<>();

    // Dynamic spawning logic
    public float originalInterval = 5.0f;
    public float alertInterval = 1.0f;
    public float alertRange = 600.0f;
}
