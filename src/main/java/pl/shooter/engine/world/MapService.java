package pl.shooter.engine.world;

import com.badlogic.gdx.Gdx;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.ecs.EntityFactory;
import java.util.List;

/**
 * Main map service.
 * Uses TiledMapLoader for all maps (V2 architecture).
 */
public class MapService {
    private final MapLoader v2Loader;
    private final ConfigService configService;
    private final java.util.Map<String, MapInfo> mapInfoCache = new java.util.HashMap<>();

    public MapService(EntityFactory entityFactory, AssetService assetService, ConfigService configService, PrefabService prefabService) {
        this.v2Loader = new TiledMapLoader(configService, entityFactory);
        this.configService = configService;
    }
    
    public void spawnEntities(MapData data) {
        if (data.tiledMap != null) {
            MapConfig config = new MapConfig();
            config.entities = data.entities;
            config.settings = new MapConfig.LevelSettings(); 

            if (data.metadata != null && data.metadata.gameplay != null) {
                config.settings.characterPrefab = data.metadata.gameplay.characterPrefab;
                config.settings.startingEquipment.weapons = data.metadata.gameplay.startingEquipment.weapons;
                config.settings.startingEquipment.ammo = data.metadata.gameplay.startingEquipment.ammo;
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

    /**
     * Returns a display-only summary of a map (name, description, dimensions),
     * read from {@code data/config.json} and the {@code data/map.tmx} header.
     * Results are cached, so repeated calls (e.g. on hover) are cheap.
     */
    public MapInfo getMapInfo(String mapId) {
        MapInfo cached = mapInfoCache.get(mapId);
        if (cached != null) return cached;

        String mapFolderPath = "assets/world/maps/" + mapId;
        String configPath = mapFolderPath + "/data/config.json";
        String tmxPath = mapFolderPath + "/data/map.tmx";

        String displayName = mapId;
        String description = null;
        try {
            MapMetadata meta = configService.loadAssetConfig(configPath, MapMetadata.class);
            if (meta != null) {
                if (meta.displayName != null && !meta.displayName.isBlank()) displayName = meta.displayName;
                description = meta.description;
            }
        } catch (Exception e) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.warn("Failed to read config.json for map {}: {}", mapId, e.getMessage());
        }

        int width = 0;
        int height = 0;
        try {
            com.badlogic.gdx.files.FileHandle tmx = Gdx.files.internal(tmxPath);
            if (tmx.exists()) {
                com.badlogic.gdx.utils.XmlReader.Element root = new com.badlogic.gdx.utils.XmlReader().parse(tmx);
                width = root.getIntAttribute("width", 0);
                height = root.getIntAttribute("height", 0);
            }
        } catch (Exception e) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.warn("Failed to read map.tmx header for map {}: {}", mapId, e.getMessage());
        }

        MapInfo info = new MapInfo(mapId, displayName, description, width, height);
        mapInfoCache.put(mapId, info);
        return info;
    }

    /**
     * Loads a map by its folder name under {@code assets/world/maps}.
     * <p>
     * Both log lines are new, and worth the noise: until they were added <b>nothing in the engine
     * recorded which map was being loaded, or from where</b>. The only line in the log that even
     * mentioned a map came incidentally from the lighting setup afterwards, so a map that failed to
     * load looked as though the failure came from nowhere.
     * <p>
     * The first line is deliberately emitted <em>before</em> the load rather than after, so it
     * survives a throw from {@code TiledMapLoader} and names the map that caused it.
     */
    public MapData loadMap(String mapId) {
        String mapFolderPath = "assets/world/maps/" + mapId;
        String tmxPath = mapFolderPath + "/data/map.tmx";
        if (Gdx.files.internal(tmxPath).exists()) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug(
                    "Loading map: folder '{}', path '{}', tmx '{}'", mapId, mapFolderPath, tmxPath);

            MapData data = v2Loader.load(mapFolderPath);

            // Replaces an `if (data.metadata != null) {}` that sat here with an empty body. The null
            // check it performed is the useful part, so it is kept — as a guard on what is reported.
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug(
                    "Loaded map '{}': displayName '{}', {} entities",
                    mapId,
                    data.metadata != null ? data.metadata.displayName : "<no metadata>",
                    data.entities != null ? data.entities.size() : 0);
            return data;
        }
        throw new IllegalStateException("Map not found or not in Tiled format: " + mapId);
    }
}
