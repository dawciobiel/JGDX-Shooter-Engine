package pl.shooter.engine.world;

import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver;
import pl.shooter.engine.config.ConfigService;
import java.util.ArrayList;

/**
 * Modern loader for Tiled-based maps (expects .tmx / XML).
 */
public class TiledMapLoader implements MapLoader {
    private final ConfigService configService;

    public TiledMapLoader(ConfigService configService) {
        this.configService = configService;
    }

    @Override
    public MapData load(String mapFolderPath) {
        String mapFilePath = mapFolderPath + "/map.tmx";
        
        MapData data = new MapData();
        
        // 1. Load Tiled Map using LibGDX TmxMapLoader with root resolver
        data.tiledMap = new TmxMapLoader(new InternalFileHandleResolver()).load(mapFilePath);
        
        // 2. Load Meta
        data.metadata = configService.loadAssetConfig(mapFolderPath + "/map.meta.json", MapMetadata.class);
        
        // 3. Extract entities from Tiled Object Layer
        data.entities = new ArrayList<>();
        com.badlogic.gdx.maps.MapLayer entityLayer = data.tiledMap.getLayers().get("entities");
        if (entityLayer != null) {
            for (com.badlogic.gdx.maps.MapObject object : entityLayer.getObjects()) {
                EntityPlacement placement = new EntityPlacement();
                placement.x = object.getProperties().get("x", Float.class);
                placement.y = object.getProperties().get("y", Float.class);
                placement.role = object.getProperties().get("entityType", String.class);
                
                // Try reading 'prefab' property first, fallback to name
                String prefab = object.getProperties().get("prefab", String.class);
                placement.prefabPath = (prefab != null) ? prefab : object.getName();
                
                data.entities.add(placement);
            }
        }
        
        return data;
    }
}
