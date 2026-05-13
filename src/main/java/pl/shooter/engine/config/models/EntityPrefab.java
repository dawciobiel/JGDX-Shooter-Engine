package pl.shooter.engine.config.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;

/**
 * Modern Entity Prefab for ECS-light.
 * Defines a set of components and their configuration.
 * Supports single inheritance via the 'parent' field.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class EntityPrefab {
    public String version = "1.0.0";
    public String type;
    public String parent; // Path to the parent prefab
    public Map<String, JsonNode> components;
}
