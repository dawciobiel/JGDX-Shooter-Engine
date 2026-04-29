package pl.shooter.engine.config.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Defines the physical and visual properties of a projectile in the game world.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProjectilePrefab {
    public int version;
    public String name;
    public float baseDamage = 10f;
    public float speed = 600f;
    public float radius = 4f;
    public float visualWidth = 0;
    public float visualHeight = 0;
    public String texturePath;
    public boolean canBeDestroyed = false;
    public int health = 1;
    public ExplosionData explosion = null;

    public static class ExplosionData {
        public float radius = 50f;
        public float areaDamage = 50f;
        public float pushForce = 300f;
        public String particleEffect;
        public String soundEffect;
        public boolean destroysTerrain = false;
    }
}
