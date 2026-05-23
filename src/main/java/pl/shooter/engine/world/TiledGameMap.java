package pl.shooter.engine.world;

import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import pl.shooter.engine.logging.EngineLoggers;

/**
 * Adapter to treat TiledMap as a GameMap.
 */
public class TiledGameMap implements GameMap {
    private final TiledMap tiledMap;

    public TiledGameMap(TiledMap tiledMap) {
        this.tiledMap = tiledMap;
    }
    
    public TiledMap getTiledMap() {
        return tiledMap;
    }

    @Override
    public float getWidth() {
        return tiledMap.getProperties().get("width", Integer.class) * tiledMap.getProperties().get("tilewidth", Integer.class);
    }

    @Override
    public float getHeight() {
        return tiledMap.getProperties().get("height", Integer.class) * tiledMap.getProperties().get("tileheight", Integer.class);
    }

    @Override
    public boolean isWalkable(float x, float y) {
        com.badlogic.gdx.maps.MapLayer layer = tiledMap.getLayers().get("walls");
        if (layer == null) {
             EngineLoggers.ENGINE.debug("Map layer 'walls' not found");
             return true;
        }
        
        if (layer instanceof com.badlogic.gdx.maps.tiled.TiledMapTileLayer) {
            com.badlogic.gdx.maps.tiled.TiledMapTileLayer tileLayer = (com.badlogic.gdx.maps.tiled.TiledMapTileLayer) layer;
            int tileX = (int) (x / tiledMap.getProperties().get("tilewidth", Integer.class));
            int tileY = (int) (y / tiledMap.getProperties().get("tileheight", Integer.class));
            boolean walkable = tileLayer.getCell(tileX, tileY) == null;
            if (!walkable) EngineLoggers.ENGINE.debug("Tile at {},{} is not walkable", tileX, tileY);
            return walkable;
        } else if (layer instanceof com.badlogic.gdx.maps.MapLayer) {
            // Since "walls" is an ObjectGroup in Tiled, we check if x,y is inside any object
            for (com.badlogic.gdx.maps.MapObject object : layer.getObjects()) {
                if (object instanceof com.badlogic.gdx.maps.objects.RectangleMapObject) {
                    com.badlogic.gdx.math.Rectangle rect = ((com.badlogic.gdx.maps.objects.RectangleMapObject) object).getRectangle();
                    if (rect.contains(x, y)) {
                        EngineLoggers.ENGINE.debug("Point {},{} in rectangle {}", x, y, rect);
                        return false;
                    }
                }
            }
            return true;
        }
        return true;
    }

    @Override
    public float getSpeedMultiplier(float x, float y) {
        return 1.0f;
    }

    @Override
    public Tile getTile(float x, float y) {
        return null; // TODO: Implement if needed
    }
}
