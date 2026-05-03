package pl.shooter.engine.world;

import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.EntityFactory;

/**
 * Modern map service (V2).
 * Handles loading of new map architectures based on Tiled (.tmj) files.
 */
public class MapServiceV2 {
    private final EntityFactory entityFactory;
    private final AssetService assetService;
    private final ConfigService configService;

    public MapServiceV2(EntityFactory entityFactory, AssetService assetService, ConfigService configService) {
        this.entityFactory = entityFactory;
        this.assetService = assetService;
        this.configService = configService;
    }

    public MapConfig loadMap(String mapFolderPath) {
        try {
            MapConfig aggregate = new MapConfig();
            assetService.setCurrentMapFolder(mapFolderPath);

            // 1. Load map.tmj (Tiled Map)
            pl.shooter.engine.world.tmj.TmjMap tmj = configService.loadAssetConfig(mapFolderPath + "/map.tmj", pl.shooter.engine.world.tmj.TmjMap.class);
            if (tmj != null) {
                // Map tmj layers to aggregate.tileLayer (Simplified)
                aggregate.tileLayer = new MapConfig.TileLayer();
                // Find ground layer
                for (pl.shooter.engine.world.tmj.TmjLayer layer : tmj.layers) {
                    if ("ground".equals(layer.name)) {
                        // TODO: Map List<Integer> to int[][]
                    }
                    if ("entities".equals(layer.name)) {
                        aggregate.entities = new java.util.ArrayList<>();
                        for (pl.shooter.engine.world.tmj.TmjObject obj : layer.objects) {
                            MapConfig.EntityEntry entry = new MapConfig.EntityEntry();
                            entry.x = obj.x;
                            entry.y = obj.y;
                            for (pl.shooter.engine.world.tmj.TmjProperty prop : obj.properties) {
                                if ("entityType".equals(prop.name)) entry.role = prop.value.toString();
                            }
                            aggregate.entities.add(entry);
                        }
                    }
                }
            }

            // 2. Load map.meta.json
            MapConfig.LevelSettings settings = configService.loadAssetConfig(mapFolderPath + "/map.meta.json", MapConfig.LevelSettings.class);
            if (settings != null) aggregate.settings = settings;

            return aggregate;
        } catch (Exception e) {
            System.err.println("[MapServiceV2] ERROR: " + e.getMessage());
            return null;
        }
    }
}
