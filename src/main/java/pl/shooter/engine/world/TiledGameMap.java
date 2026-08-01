package pl.shooter.engine.world;

import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter to treat TiledMap as a GameMap.
 * Includes performance optimizations for O(1) walkability lookups.
 */
public class TiledGameMap implements GameMap {
    private final TiledMap tiledMap;
    private final int tileWidth;
    private final int tileHeight;
    private final int mapWidth;
    private final int mapHeight;

    // Optimization: Spatial cache for wall objects
    private final List<Rectangle>[][] spatialCache;

    /**
     * Terrain type per tile, {@code null} where the map declares none.
     * <p>
     * Read once from the {@code terrain} object layer, which is shaped exactly like {@code walls}:
     * rectangles, each carrying a Tiled class ({@code type="MUD"}) naming a {@link Tile}. One puddle is
     * one rectangle rather than a painted run of cells, and the rectangle-to-tile loop below is the
     * same one walls already used.
     * <p>
     * {@code null} rather than {@code GROUND} outside those rectangles, because that is the contract
     * {@code MapSystem} already reads: it treats {@code null} as "no terrain here" and applies a
     * multiplier of 1.0. Filling the grid with GROUND would also make every step across the map edge
     * of a puddle publish a TerrainChangeEvent to and from GROUND, which nothing wants.
     */
    private final Tile[][] terrainGrid;

    @SuppressWarnings("unchecked")
    public TiledGameMap(TiledMap tiledMap) {
        this.tiledMap = tiledMap;
        this.tileWidth = tiledMap.getProperties().get("tilewidth", Integer.class);
        this.tileHeight = tiledMap.getProperties().get("tileheight", Integer.class);
        this.mapWidth = tiledMap.getProperties().get("width", Integer.class);
        this.mapHeight = tiledMap.getProperties().get("height", Integer.class);

        // Initialize spatial cache
        this.spatialCache = new ArrayList[mapWidth][mapHeight];
        
        MapLayer wallLayer = tiledMap.getLayers().get("walls");
        if (wallLayer != null && !(wallLayer instanceof TiledMapTileLayer)) {
            for (MapObject object : wallLayer.getObjects()) {
                if (object instanceof RectangleMapObject rectObj) {
                    Rectangle rect = rectObj.getRectangle();
                    
                    // Register rectangle in all overlapping tiles
                    int startX = Math.max(0, (int) (rect.x / tileWidth));
                    int startY = Math.max(0, (int) (rect.y / tileHeight));
                    int endX = Math.min(mapWidth - 1, (int) ((rect.x + rect.width) / tileWidth));
                    int endY = Math.min(mapHeight - 1, (int) ((rect.y + rect.height) / tileHeight));

                    for (int x = startX; x <= endX; x++) {
                        for (int y = startY; y <= endY; y++) {
                            if (spatialCache[x][y] == null) spatialCache[x][y] = new ArrayList<>();
                            spatialCache[x][y].add(rect);
                        }
                    }
                }
            }
        }

        this.terrainGrid = new Tile[mapWidth][mapHeight];
        MapLayer terrainLayer = tiledMap.getLayers().get("terrain");
        if (terrainLayer != null && !(terrainLayer instanceof TiledMapTileLayer)) {
            for (MapObject object : terrainLayer.getObjects()) {
                if (!(object instanceof RectangleMapObject rectObj)) continue;
                Tile type = parseTile(object.getProperties().get("type", String.class));
                if (type == null) continue;

                Rectangle rect = rectObj.getRectangle();
                int startX = Math.max(0, (int) (rect.x / tileWidth));
                int startY = Math.max(0, (int) (rect.y / tileHeight));
                int endX = Math.min(mapWidth - 1, (int) ((rect.x + rect.width) / tileWidth));
                int endY = Math.min(mapHeight - 1, (int) ((rect.y + rect.height) / tileHeight));

                for (int x = startX; x <= endX; x++) {
                    for (int y = startY; y <= endY; y++) {
                        terrainGrid[x][y] = type;
                    }
                }
            }
        }
    }

    /**
     * Maps a Tiled class name onto a {@link Tile}, ignoring anything that is not one.
     * <p>
     * An unknown name is skipped with a warning rather than failing the load: a typo in a map should
     * cost that one puddle, not the map. Note that WALL is deliberately accepted too — walls are
     * declared in their own layer, but nothing is gained by rejecting it here.
     */
    private static Tile parseTile(String name) {
        if (name == null || name.isEmpty()) return null;
        try {
            return Tile.valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException unknown) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.warn(
                    "Unknown terrain type '{}' in the map's terrain layer; expected one of {}",
                    name, java.util.Arrays.toString(Tile.values()));
            return null;
        }
    }
    
    /**
     * Converts a world coordinate to a tile index.
     * <p>
     * {@code Math.floor} rather than a cast: a cast truncates toward zero, so {@code (int) (-5 / 32f)}
     * is 0, and a point just off the left or bottom edge lands on tile 0 instead of outside the map.
     * The bounds checks that follow then pass on a coordinate that should have failed them. Found by
     * {@code TiledGameMapTerrainTest}, and it applied to {@code isWalkable} just as much as to the new
     * terrain lookup.
     */
    private static int tileIndex(float coordinate, int tileSize) {
        return (int) Math.floor(coordinate / tileSize);
    }

    public TiledMap getTiledMap() {
        return tiledMap;
    }

    @Override
    public float getWidth() {
        return mapWidth * tileWidth;
    }

    @Override
    public float getHeight() {
        return mapHeight * tileHeight;
    }

    @Override
    public boolean isWalkable(float x, float y) {
        int tileX = tileIndex(x, tileWidth);
        int tileY = tileIndex(y, tileHeight);

        if (tileX < 0 || tileX >= mapWidth || tileY < 0 || tileY >= mapHeight) return false;

        MapLayer layer = tiledMap.getLayers().get("walls");
        if (layer == null) return true;

        if (layer instanceof TiledMapTileLayer tileLayer) {
            return tileLayer.getCell(tileX, tileY) == null;
        } else {
            // Optimized spatial lookup
            List<Rectangle> localWalls = spatialCache[tileX][tileY];
            if (localWalls == null) return true;
            
            for (Rectangle rect : localWalls) {
                if (rect.contains(x, y)) return false;
            }
            return true;
        }
    }

    @Override
    public float getSpeedMultiplier(float x, float y) {
        // Also hard-coded to 1.0 until now, which is why pathfinding never routed around mud:
        // NavigationGraph weights edges by this, and RenderSystem's legacy tinting reads it too.
        Tile tile = getTile(x, y);
        return tile != null ? tile.speedMultiplier : 1.0f;
    }

    @Override
    public Tile getTile(float x, float y) {
        int tileX = tileIndex(x, tileWidth);
        int tileY = tileIndex(y, tileHeight);
        if (tileX < 0 || tileX >= mapWidth || tileY < 0 || tileY >= mapHeight) return null;
        return terrainGrid[tileX][tileY];
    }
}
