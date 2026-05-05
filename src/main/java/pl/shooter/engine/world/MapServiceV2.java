package pl.shooter.engine.world;

import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.models.PlayerConfig;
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
                aggregate.tmjMap = tmj;
                aggregate.entities = new java.util.ArrayList<>();
                
                // Find entity layer
                for (pl.shooter.engine.world.tmj.TmjLayer layer : tmj.layers) {
                    if ("entities".equals(layer.name) || "objects".equals(layer.name)) {
                        for (pl.shooter.engine.world.tmj.TmjObject obj : layer.objects) {
                            MapConfig.EntityEntry entry = new MapConfig.EntityEntry();
                            entry.x = obj.x;
                            entry.y = tmj.height * tmj.tileheight - obj.y; // Tiled uses top-left, we use bottom-left
                            entry.role = obj.type != null && !obj.type.isEmpty() ? obj.type : obj.name;
                            
                            // Handle custom properties
                            if (obj.properties != null) {
                                for (pl.shooter.engine.world.tmj.TmjProperty prop : obj.properties) {
                                    if ("prefabPath".equals(prop.name)) entry.prefabPath = prop.value.toString();
                                    if ("role".equals(prop.name)) entry.role = prop.value.toString();
                                }
                            }
                            
                            if (entry.prefabPath == null && entry.role != null) {
                                entry.prefabPath = entry.role; // Fallback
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
            e.printStackTrace();
            return null;
        }
    }

    public void spawnEntities(MapConfig config) {
        if (config.entities == null) return;
        PlayerConfig playerConfig = configService.loadAssetConfig("assets/data/configs/player.json", PlayerConfig.class);

        for (MapConfig.EntityEntry entry : config.entities) {
            if ("PLAYER".equalsIgnoreCase(entry.role)) {
                entityFactory.createPlayer(entry.x, entry.y, playerConfig, config.settings.startingEquipment);
            } else if (entry.prefabPath != null) {
                entityFactory.instantiate(entry.prefabPath, entry.role != null ? entry.role.toUpperCase() : "OBJECT", entry.x, entry.y);
            }
        }
    }
}
