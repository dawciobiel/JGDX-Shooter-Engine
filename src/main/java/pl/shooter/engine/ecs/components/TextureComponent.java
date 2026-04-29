package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.config.models.CharacterPrefab;
import pl.shooter.engine.config.models.ProjectilePrefab;

/**
 * Stores the reference to a texture asset.
 */
public class TextureComponent implements Component {
    public String assetPath;
    public float width;
    public float height;

    public TextureComponent() {} 
    public TextureComponent(String assetPath, float width, float height) {
        this.assetPath = assetPath;
        this.width = width;
        this.height = height;
    }

    public TextureComponent(CharacterPrefab prefab) {
        this.assetPath = prefab.visuals.texturePath;
        this.width = prefab.visuals.frameWidth;
        this.height = prefab.visuals.frameHeight;
    }

    public TextureComponent(ProjectilePrefab prefab) {
        if (prefab == null || prefab.data == null) {
            System.err.println("[TextureComponent] ERROR: Projectile prefab or data is null!");
            return;
        }
        this.assetPath = prefab.data.texturePath;
        System.out.println("[TextureComponent] Loading texture: " + this.assetPath);
        
        // Use custom visual size if defined, otherwise fallback to radius
        this.width = prefab.data.visualWidth > 0 ? prefab.data.visualWidth : prefab.data.radius * 2;
        this.height = prefab.data.visualHeight > 0 ? prefab.data.visualHeight : prefab.data.radius * 2;
    }
}
