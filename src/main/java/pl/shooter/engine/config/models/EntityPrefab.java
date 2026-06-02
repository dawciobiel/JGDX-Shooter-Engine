package pl.shooter.engine.config.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;

/**
 * Modern Entity Prefab for ECS-light.
 * Defines a set of components and their configuration.
 * Supports single inheritance via 'parent' and composition via 'templates'.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class EntityPrefab {
    public String version = "1.0.0";
    public String type;
    public String parent; // Backward compatibility: Path to the parent prefab
    public List<String> templates; // Modern: List of template paths to merge
    public Map<String, Object> components;
}
