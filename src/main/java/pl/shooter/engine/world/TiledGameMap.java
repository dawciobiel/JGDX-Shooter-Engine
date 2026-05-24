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
        int tileX = (int) (x / tileWidth);
        int tileY = (int) (y / tileHeight);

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
        return 1.0f;
    }

    @Override
    public Tile getTile(float x, float y) {
        return null;
    }
}
