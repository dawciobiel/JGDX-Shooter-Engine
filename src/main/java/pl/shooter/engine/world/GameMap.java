package pl.shooter.engine.world;

/**
 * Defines the contract for any game map (static or procedural).
 */
public interface GameMap {
    float getWidth();
    float getHeight();
    
    /**
     * Checks if a specific coordinate is within map bounds and walkable.
     */
    boolean isWalkable(float x, float y);
    
    /**
     * Returns the speed multiplier of the tile at given coordinates.
     */
    float getSpeedMultiplier(float x, float y);

    /**
     * Returns the Tile type at given coordinates.
     */
    Tile getTile(float x, float y);

    /**
     * Checks if a circular area is walkable.
     * Uses 4 cardinal points for small objects (radius < 10) and 8 points for larger units.
     */
    default boolean isAreaWalkable(float x, float y, float radius) {
        if (!isWalkable(x, y)) return false;
        if (radius <= 0f) return true;

        // Low precision for small objects (projectiles) - only 4 cardinal points
        if (radius < 10f) {
            if (!isWalkable(x + radius, y)) return false;
            if (!isWalkable(x - radius, y)) return false;
            if (!isWalkable(x, y + radius)) return false;
            if (!isWalkable(x, y - radius)) return false;
            return true;
        }

        // High precision (8 points) for large units
        if (!isWalkable(x + radius, y)) return false;
        if (!isWalkable(x - radius, y)) return false;
        if (!isWalkable(x, y + radius)) return false;
        if (!isWalkable(x, y - radius)) return false;

        float diag = radius * 0.7071f;
        if (!isWalkable(x + diag, y + diag)) return false;
        if (!isWalkable(x - diag, y + diag)) return false;
        if (!isWalkable(x + diag, y - diag)) return false;
        if (!isWalkable(x - diag, y - diag)) return false;

        return true;
    }
}
