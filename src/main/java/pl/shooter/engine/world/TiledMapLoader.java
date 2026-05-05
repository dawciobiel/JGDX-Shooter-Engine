package pl.shooter.engine.world;

import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.config.models.PlayerConfig;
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
        
        // 3. Extract entities from Tiled Object Layer
        data.entities = new ArrayList<>();
        com.badlogic.gdx.maps.MapLayer entityLayer = data.tiledMap.getLayers().get("entities");
        if (entityLayer != null) {
            for (com.badlogic.gdx.maps.MapObject object : entityLayer.getObjects()) {
                MapConfig.EntityEntry entry = new MapConfig.EntityEntry();
                entry.x = object.getProperties().get("x", Float.class);
                entry.y = object.getProperties().get("y", Float.class);
                entry.role = object.getProperties().get("entityType", String.class);
                
                String prefab = object.getProperties().get("prefab", String.class);
                entry.prefabPath = (prefab != null) ? prefab : object.getName();
                
                data.entities.add(entry);
            }
        }
        
        return data;
    }

    @Override
    public void spawnEntities(MapConfig config) {
        if (config.entities == null) return;
        PlayerConfig playerConfig = configService.loadAssetConfig("assets/data/configs/player.json", PlayerConfig.class);

        for (MapConfig.EntityEntry entry : config.entities) {
            if ("PLAYER".equalsIgnoreCase(entry.role)) {
                entityFactory.createPlayer(entry.x, entry.y, playerConfig, config.settings.startingEquipment);
            } else if (entry.prefabPath != null) {
                entityFactory.instantiate(entry.prefabPath, entry.x, entry.y);
            }
        }
    }
}
