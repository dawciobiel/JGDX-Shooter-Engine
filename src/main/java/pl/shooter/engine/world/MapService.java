package pl.shooter.engine.world;

import com.badlogic.gdx.Gdx;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.ecs.EntityFactory;
import java.util.List;

/**
 * Main map service.
 * Delegates to appropriate loader based on map architecture.
 */
public class MapService {
    private final MapLoader v1Loader;
    private final MapLoader v2Loader;
    
    public MapService(EntityFactory entityFactory, AssetService assetService, ConfigService configService, PrefabService prefabService) {
        this.v1Loader = new LegacyMapLoader(entityFactory, assetService, configService, prefabService);
        this.v2Loader = new TiledMapLoader(configService, entityFactory);
    }
    
    public void spawnEntities(MapData data) {
        if (data.legacyConfig != null) {
            v1Loader.spawnEntities(data.legacyConfig);
        } else if (data.tiledMap != null) {
            MapConfig config = new MapConfig();
            config.entities = data.entities;
            config.settings = new MapConfig.LevelSettings(); 

            if (data.metadata != null && data.metadata.gameplay != null) {
                config.settings.characterPrefab = data.metadata.gameplay.characterPrefab;
                config.settings.startingEquipment.weapons = data.metadata.gameplay.startingEquipment.weapons;
                config.settings.startingEquipment.ammo = data.metadata.gameplay.startingEquipment.ammo;
            }
 else {
            }

            v2Loader.spawnEntities(config);
        }
    }
    
    public List<String> getAvailableMaps() {
        String worldPath = "assets/world/maps";
        com.badlogic.gdx.files.FileHandle mapsDir = Gdx.files.internal(worldPath);
        java.util.List<String> mapIds = new java.util.ArrayList<>();
        
        if (mapsDir.exists() && mapsDir.isDirectory()) {
            for (com.badlogic.gdx.files.FileHandle folder : mapsDir.list()) {
                if (folder.isDirectory()) {
                    com.badlogic.gdx.files.FileHandle dataDir = folder.child("data");
                    boolean hasTmx = dataDir.child("map.tmx").exists();
                    boolean hasJson = dataDir.child("map.json").exists();
                    pl.shooter.engine.logging.EngineLoggers.ENGINE.trace("Checking {}: hasTmx={}, hasJson={}", folder.name(), hasTmx, hasJson);
                    if (hasTmx || hasJson) {
                        mapIds.add(folder.name());
                    }
                }
            }
        }
        mapIds.sort(String.CASE_INSENSITIVE_ORDER);
        return mapIds;
    }

    public MapData loadMap(String mapId) {
        String mapFolderPath = "assets/world/maps/" + mapId;
        if (Gdx.files.internal(mapFolderPath + "/data/map.tmx").exists()) {
            MapData data = v2Loader.load(mapFolderPath);
            if (data.metadata != null) {
            }
            return data;
        }
        return v1Loader.load(mapFolderPath);
    }
}
