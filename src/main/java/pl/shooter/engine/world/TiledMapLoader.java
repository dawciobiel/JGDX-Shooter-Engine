package pl.shooter.engine.world;

import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.config.models.PlayerConfig;
import java.util.ArrayList;
import java.util.Map;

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
        data.entities = new ArrayList<>();
        com.badlogic.gdx.maps.MapLayer entityLayer = data.tiledMap.getLayers().get("entities");
        if (entityLayer != null) {
            for (com.badlogic.gdx.maps.MapObject object : entityLayer.getObjects()) {
                com.badlogic.gdx.maps.MapProperties props = object.getProperties();
                
                MapConfig.EntityEntry entry = new MapConfig.EntityEntry();
                entry.x = props.get("x", Float.class);
                entry.y = props.get("y", Float.class);
                
                Object roleObj = props.get("role");
                entry.role = roleObj != null ? roleObj.toString() : null;
                
                Object prefabObj = props.get("prefab");
                entry.prefabPath = prefabObj != null ? prefabObj.toString() : null;
                
                data.entities.add(entry);
            }
        }
        
        return data;
    }

    @Override
    public void spawnEntities(MapConfig config) {
        if (config.entities == null) return;
        PlayerConfig playerConfig = configService.loadAssetConfig("assets/data/configs/player.json", PlayerConfig.class);
        Map<String, String> roles = configService.getEngineConfig().entityRoles;

        for (MapConfig.EntityEntry entry : config.entities) {
            String roleFolder = roles.getOrDefault(entry.role.toUpperCase(), "entities");
            String fullPrefabPath = roleFolder + "/" + entry.prefabPath;

            if ("PLAYER".equalsIgnoreCase(entry.role)) {
                entityFactory.createPlayer(entry.x, entry.y, playerConfig, config.settings.startingEquipment);
            } else if (entry.prefabPath != null) {
                entityFactory.instantiate(fullPrefabPath, entry.x, entry.y);
            }
        }
    }
}
