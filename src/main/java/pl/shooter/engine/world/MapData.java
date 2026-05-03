package pl.shooter.engine.world;

import com.badlogic.gdx.maps.tiled.TiledMap;
import pl.shooter.engine.world.tmj.TmjMap;
import java.util.List;

/**
 * Ujednolicony model danych mapy dla silnika.
 * Abstrahuje od formatu pliku (JSON/TMJ).
 */
public class MapData {
    public String mapId;
    public String displayName;
    
    // LibGDX natywnie obsługuje renderowanie i kolizje przez TiledMap
    public TiledMap tiledMap;
    public TmjMap tmjMap;
    
    // Dane konfiguracyjne dla silnika (z map.meta.json)
    public MapMetadata metadata;
    
    // Lista encji do zrespawnowania przez EntityFactory
    public List<MapConfig.EntityEntry> entities;

    public MapConfig legacyConfig;
}
