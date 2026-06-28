package pl.shooter.engine.ecs.components;

/**
 * Statistics for a specific weapon, tracked independently per weapon type.
 */
public class WeaponStats {
    public int shotsFired = 0;
    public int shotsHit = 0;
    public int kills = 0;

    public WeaponStats() {}

    /**
     * Accuracy as a ratio in [0, 1]; returns 0 when no shots have been fired.
     */
    public float getAccuracy() {
        return shotsFired <= 0 ? 0f : (float) shotsHit / shotsFired;
    }
}
