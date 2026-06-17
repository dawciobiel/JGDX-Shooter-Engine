package pl.shooter.engine.ecs;

/**
 * Defines standard bitmask categories for collision filtering.
 */
public class CollisionLayers {
    public static final int NONE = 0;
    public static final int WALL = 1;
    public static final int PLAYER = 2;
    public static final int ENEMY = 4;
    public static final int PLAYER_PROJ = 8;
    public static final int ENEMY_PROJ = 16;
    public static final int PICKUP = 32;
    public static final int TRIGGER = 64;
    public static final int OBJECT = 128;
    
    public static final int EVERYTHING = 0xFFFFFFFF;

    /**
     * Helper to resolve string category name to bitmask.
     */
    public static int fromString(String name) {
        if (name == null) return EVERYTHING;
        return switch (name.toUpperCase()) {
            case "WALL" -> WALL;
            case "PLAYER" -> PLAYER;
            case "ENEMY" -> ENEMY;
            case "PLAYER_PROJ" -> PLAYER_PROJ;
            case "ENEMY_PROJ" -> ENEMY_PROJ;
            case "PICKUP" -> PICKUP;
            case "TRIGGER" -> TRIGGER;
            case "OBJECT" -> OBJECT;
            case "NONE" -> NONE;
            default -> EVERYTHING;
        };
    }
}
