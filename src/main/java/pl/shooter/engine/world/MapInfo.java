package pl.shooter.engine.world;

/**
 * Lightweight, display-only summary of a map, used by the map selection screen.
 * Combines metadata from {@code data/config.json} with the dimensions read from
 * the {@code data/map.tmx} header.
 */
public class MapInfo {
    public final String mapId;
    public final String displayName;
    public final String description;
    public final int width;
    public final int height;

    public MapInfo(String mapId, String displayName, String description, int width, int height) {
        this.mapId = mapId;
        this.displayName = displayName;
        this.description = description;
        this.width = width;
        this.height = height;
    }
}
