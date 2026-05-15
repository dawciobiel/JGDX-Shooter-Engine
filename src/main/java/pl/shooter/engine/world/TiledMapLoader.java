package pl.shooter.engine.world;

import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityRole;
import java.util.ArrayList;
import java.util.List;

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
        List<MapConfig.EntityEntry> entities = new ArrayList<>();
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
                    
                    entities.add(entry);
                }
            }
        }
        
        data.entities = entities;
        return data;
    }

    @Override
    public void spawnEntities(MapConfig config) {
        if (config.entities == null) return;

        for (MapConfig.EntityEntry entry : config.entities) {
            EntityRole role = EntityRole.valueOf(entry.role != null ? entry.role.toUpperCase() : "OBJECT");
            if (role == EntityRole.PLAYER) {
                String characterPrefab = entry.prefabPath != null ? entry.prefabPath : config.settings.characterPrefab;
                Entity player = entityFactory.createPlayer(entry.x, entry.y, "assets/data/configs/session.toml", characterPrefab, config.settings.startingEquipment);
                if (player != null) {
                }
            } else if (entry.prefabPath != null) {
                entityFactory.instantiate(role, entry.prefabPath, entry.x, entry.y);
            }
        }
    }
}
