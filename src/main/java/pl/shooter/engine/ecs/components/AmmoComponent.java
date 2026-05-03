package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Stores properties of a specific ammunition type.
 */
public class AmmoComponent implements Component {
    public String id;
    public String name;
    public String category; // e.g. "9MM"
    
    // Modifiers
    public float damageMultiplier = 1.0f;
    public float spreadMultiplier = 1.0f;
    public int projectilesPerUnit = 1;
    
    public String projectilePrefabPath;
    public String iconPath;

    public AmmoComponent() {}
}
