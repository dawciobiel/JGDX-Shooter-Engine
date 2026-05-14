package pl.shooter.engine.world;

import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityRole;
import java.util.ArrayList;

/**
 * Modern loader for Tiled-based maps (expects .tmx / XML).
 */
public class TiledMapLoader implements MapLoader {
    private final ConfigService configService;
    private final EntityFactory entityFactory;

    public TiledMapLoader(ConfigService configService, EntityFactory entityFactory) {
        this.configService = configService;
        this.entityFactory = entityFactory;
    }

    @Override
    public MapData load(String mapFolderPath) {
        String dataPath = mapFolderPath + "/data";
        String mapFilePath = dataPath + "/map.tmx";
        
        MapData data = new MapData();
        
        // 1. Load Tiled Map
        data.tiledMap = new TmxMapLoader(new InternalFileHandleResolver()).load(mapFilePath);
        
        // 2. Load Meta (config.json)
        data.metadata = configService.loadAssetConfig(dataPath + "/config.json", MapMetadata.class);
        if (data.metadata == null) {
            System.err.println("[TiledMapLoader] WARNING: Could not load metadata from " + dataPath + "/config.json");
        } else {
            System.out.println("[TiledMapLoader] Loaded metadata successfully");
        }
        
        // 3. Extract entities from Tiled Object Layer
        System.out.println("[TiledMapLoader] Available layers: ");
        for (com.badlogic.gdx.maps.MapLayer layer : data.tiledMap.getLayers()) {
            System.out.println("  - " + layer.getName() + " (type: " + layer.getClass().getSimpleName() + ")");
        }
        
        data.entities = new ArrayList<>();
        com.badlogic.gdx.maps.MapLayer entityLayer = data.tiledMap.getLayers().get("entities");
        if (entityLayer != null) {
            for (com.badlogic.gdx.maps.MapObject object : entityLayer.getObjects()) {
                if (object instanceof com.badlogic.gdx.maps.objects.RectangleMapObject rect) {
                    com.badlogic.gdx.maps.MapProperties props = object.getProperties();
                    
                    MapConfig.EntityEntry entry = new MapConfig.EntityEntry();
                    entry.x = rect.getRectangle().x;
                    entry.y = rect.getRectangle().y;
                    
                    Object roleObj = props.get("role");
                    entry.role = roleObj != null ? roleObj.toString() : null;
                    
                    Object prefabObj = props.get("prefab");
                    entry.prefabPath = prefabObj != null ? prefabObj.toString() : null;
                    
                    data.entities.add(entry);
                    System.out.println("[TiledMapLoader] Found entity entry: " + entry.role + " at " + entry.x + ", " + entry.y);
                }
            }
        }
        
        return data;
    }

    @Override
    public void spawnEntities(MapConfig config) {
        System.err.println("[DEBUG] [TiledMapLoader] Liczba encji w configu: " + (config.entities != null ? config.entities.size() : "NULL"));
        if (config.entities == null) return;

        for (MapConfig.EntityEntry entry : config.entities) {
            EntityRole role = EntityRole.valueOf(entry.role != null ? entry.role.toUpperCase() : "OBJECT");
            if (role == EntityRole.PLAYER) {
                String characterPrefab = entry.prefabPath != null ? entry.prefabPath : config.settings.characterPrefab;
                Entity player = entityFactory.createPlayer(entry.x, entry.y, "assets/data/configs/session.toml", characterPrefab, config.settings.startingEquipment);
                if (player != null) {
                    System.out.println("[TiledMapLoader] Gracz stworzony! ID: " + player.getId());
                }
            } else if (entry.prefabPath != null) {
                entityFactory.instantiate(role, entry.prefabPath, entry.x, entry.y);
            }
        }
    }
}
