package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;
import java.util.List;

/**
 * Stores properties of a specific ammunition type.
 */
public class AmmoComponent implements Component {
    public String id;
    public String name;
    public String category; // e.g. "9MM"
    public List<String> tags; // e.g. ["bullet"]
    public String configPath;
    
    // Modifiers
    public float damageMultiplier = 1.0f;
    public float spreadMultiplier = 1.0f;
    public int projectilesPerUnit = 1;
    
    public String projectilePrefabPath;
    public String iconPath;

    public AmmoComponent() {}
}
