package pl.shooter.engine.world;

import com.badlogic.gdx.Gdx;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.PlayerConfig;
import pl.shooter.engine.ecs.EntityFactory;

import java.util.List;

/**
 * Legacy map service (V1).
 * Handles loading of older map architectures using map.json, config.json, and entities.json.
 */
public class MapServiceV1 {
    private final EntityFactory entityFactory;
    private final AssetService assetService;
    private final ConfigService configService;
    private final PrefabService prefabService;

    public MapServiceV1(EntityFactory entityFactory, AssetService assetService, ConfigService configService, PrefabService prefabService) {
        this.entityFactory = entityFactory;
        this.assetService = assetService;
        this.configService = configService;
        this.prefabService = prefabService;
    }

    public MapConfig loadMap(String mapFolderPath) {
        try {
            MapConfig aggregate = new MapConfig();
            assetService.setCurrentMapFolder(mapFolderPath);
            String dataPath = mapFolderPath + "/data";

            // 1. Tilemap
            MapConfig.TileLayer tileData = configService.loadAssetConfig(dataPath + "/map.json", MapConfig.TileLayer.class);
            if (tileData != null) aggregate.tileLayer = tileData;

            // 2. Settings (config.json)
            MapConfig.LevelSettings settings = configService.loadAssetConfig(dataPath + "/config.json", MapConfig.LevelSettings.class);
            if (settings != null) aggregate.settings = settings;

            // 3. Entities & Player Assets
            EntityListWrapper wrapper = configService.loadAssetConfig(dataPath + "/entities.json", EntityListWrapper.class);
            if (wrapper != null && wrapper.entities != null) {
                aggregate.entities = wrapper.entities;
            }

            // Preload player assets
            preloadPlayerAssets();

            // Textures
            if (aggregate.tileLayer != null && aggregate.tileLayer.tilesetPath != null) {
                assetService.loadTexture(aggregate.tileLayer.tilesetPath);
            }

            return aggregate;
        } catch (Exception e) {
            System.err.println("[MapService] CRITICAL ERROR: " + e.getMessage());
            return null;
        }
    }

    private void preloadPlayerAssets() {
        PlayerConfig pc = configService.loadAssetConfig("assets/data/configs/player.json", PlayerConfig.class);
        if (pc != null && pc.characterPrefab != null) {
            prefabService.getPrefab(pc.characterPrefab, "PLAYER");
        }
    }

    public void spawnEntities(MapConfig config) {
        if (config.entities == null) return;
        PlayerConfig playerConfig = configService.loadAssetConfig("assets/data/configs/player.json", PlayerConfig.class);
        
        for (MapConfig.EntityEntry entry : config.entities) {
            switch (entry.role.toUpperCase()) {
                case "PLAYER" -> entityFactory.createPlayer(entry.x, entry.y, playerConfig, config.settings.startingEquipment);
                case "ENEMY", "NEUTRAL", "OBJECT" -> entityFactory.instantiate(entry.prefabPath, entry.role.toUpperCase(), entry.x, entry.y);
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EntityListWrapper {
        public List<MapConfig.EntityEntry> entities;
    }
}
