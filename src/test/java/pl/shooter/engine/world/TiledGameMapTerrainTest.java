package pl.shooter.engine.world;

import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Covers reading the {@code terrain} object layer.
 * <p>
 * {@code TiledGameMap.getTile} was a one-line {@code return null;} and {@code getSpeedMultiplier} a
 * one-line {@code return 1.0f;}, so the whole {@code Tile} feature was inert on every real map: the
 * declared slowdowns — MUD 0.5, WATER 0.3, FIRE 0.8 — could never apply, {@code TerrainChangeEvent}
 * was never published, and {@code NavigationGraph} weighted every tile the same.
 * <p>
 * No OpenGL context is needed: {@code TiledMap}, {@code MapLayer} and {@code RectangleMapObject} are
 * plain data classes. The properties are set the way {@code TmxMapLoader} sets them, so a Tiled class
 * attribute ({@code type="MUD"}) arrives as a {@code "type"} property.
 */
class TiledGameMapTerrainTest {

    private static final int TILE = 32;

    /** A 10x10 map of 32px tiles, with whatever terrain rectangles are handed in. */
    private static TiledGameMap map(RectangleMapObject... terrain) {
        TiledMap tiled = new TiledMap();
        tiled.getProperties().put("tilewidth", TILE);
        tiled.getProperties().put("tileheight", TILE);
        tiled.getProperties().put("width", 10);
        tiled.getProperties().put("height", 10);

        MapLayer layer = new MapLayer();
        layer.setName("terrain");
        for (RectangleMapObject object : terrain) layer.getObjects().add(object);
        tiled.getLayers().add(layer);
        return new TiledGameMap(tiled);
    }

    private static RectangleMapObject rect(String type, float x, float y, float w, float h) {
        RectangleMapObject object = new RectangleMapObject(x, y, w, h);
        if (type != null) object.getProperties().put("type", type);
        return object;
    }

    @Test
    void aPointInsideAMudRectangleReportsMud() {
        TiledGameMap map = map(rect("MUD", 64, 64, 64, 64));

        assertEquals(Tile.MUD, map.getTile(80, 80));
        assertEquals(0.5f, map.getSpeedMultiplier(80, 80), 1e-6f);
    }

    @Test
    void aPointOutsideEveryRectangleReportsNoTerrain() {
        // null, not GROUND: MapSystem reads null as "no terrain" and applies 1.0, and filling the grid
        // with GROUND would make crossing a puddle's edge publish TerrainChangeEvent both ways.
        TiledGameMap map = map(rect("MUD", 64, 64, 64, 64));

        assertNull(map.getTile(300, 300));
        assertEquals(1.0f, map.getSpeedMultiplier(300, 300), 1e-6f);
    }

    @Test
    void twoRectanglesOfDifferentTypesBothApply() {
        TiledGameMap map = map(rect("MUD", 0, 0, 32, 32), rect("WATER", 96, 0, 32, 32));

        assertEquals(Tile.MUD, map.getTile(16, 16));
        assertEquals(Tile.WATER, map.getTile(112, 16));
        assertEquals(0.3f, map.getSpeedMultiplier(112, 16), 1e-6f);
    }

    @Test
    void aRectangleCoversEveryTileItTouches() {
        // The same rectangle-to-tile loop walls already used: one puddle, several cells.
        TiledGameMap map = map(rect("WATER", 0, 0, 96, 32));

        for (int x = 0; x < 96; x += TILE) {
            assertEquals(Tile.WATER, map.getTile(x + 1, 1), "tile at x=" + x + " missed");
        }
        assertNull(map.getTile(97 + TILE, 1), "the rectangle bled past its width");
    }

    @Test
    void anUnknownTypeIsIgnoredRatherThanFatal() {
        // A typo in a map should cost that one puddle, not the map.
        TiledGameMap map = map(rect("SWAMP", 0, 0, 32, 32));

        assertNull(map.getTile(16, 16));
    }

    @Test
    void aRectangleWithNoTypeAtAllIsIgnored() {
        TiledGameMap map = map(rect(null, 0, 0, 32, 32));

        assertNull(map.getTile(16, 16));
    }

    @Test
    void aMapWithNoTerrainLayerStillWorks() {
        // Fifteen of the sixteen maps are in this state, so this is the common case, not the edge one.
        TiledMap tiled = new TiledMap();
        tiled.getProperties().put("tilewidth", TILE);
        tiled.getProperties().put("tileheight", TILE);
        tiled.getProperties().put("width", 4);
        tiled.getProperties().put("height", 4);

        TiledGameMap map = new TiledGameMap(tiled);

        assertNull(map.getTile(16, 16));
        assertEquals(1.0f, map.getSpeedMultiplier(16, 16), 1e-6f);
    }

    @Test
    void aPointOutsideTheMapReportsNoTerrain() {
        TiledGameMap map = map(rect("MUD", 0, 0, 32, 32));

        assertNull(map.getTile(-5, -5));
        assertNull(map.getTile(10_000, 10_000));
    }
}
