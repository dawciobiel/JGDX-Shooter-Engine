package pl.shooter.engine.config.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;

/**
 * Universal schema for entity configuration files.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class EntityConfig {
    public String version = "1.0.0";
    public String type;
    public Map<String, Object> data;
    public Map<String, JsonNode> components;
}
