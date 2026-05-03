package pl.shooter.engine.world;

import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.ecs.EntityFactory;

/**
 * Adapter for legacy map architecture (V1).
 */
public class LegacyMapLoader implements MapLoader {
    private final MapServiceV1 v1;

    public LegacyMapLoader(EntityFactory entityFactory, AssetService assetService, ConfigService configService, PrefabService prefabService) {
        this.v1 = new MapServiceV1(entityFactory, assetService, configService, prefabService);
    }

    @Override
    public MapData load(String mapFolderPath) {
        MapConfig config = v1.loadMap(mapFolderPath);
        MapData data = new MapData();
        data.mapId = mapFolderPath;
        data.legacyConfig = config;
        data.entities = config.entities;
        return data;
    }

    @Override
    public void spawnEntities(MapConfig config) {
        v1.spawnEntities(config);
    }
}
