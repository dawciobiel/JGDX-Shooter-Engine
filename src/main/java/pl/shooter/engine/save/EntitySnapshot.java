package pl.shooter.engine.save;

import java.util.HashMap;
import java.util.Map;

/**
 * A snapshot of a single entity and its components.
 */
public class EntitySnapshot {
    public int id;
    public String role;
    public String prefabPath;
    
    /**
     * Map of component alias (e.g. "Transform") to its data.
     */
    public Map<String, Object> components = new HashMap<>();

    public EntitySnapshot() {}

    public EntitySnapshot(int id, String role, String prefabPath) {
        this.id = id;
        this.role = role;
        this.prefabPath = prefabPath;
    }
}
