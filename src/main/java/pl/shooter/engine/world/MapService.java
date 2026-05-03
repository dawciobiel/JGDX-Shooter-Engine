package pl.shooter.engine.world;

import com.badlogic.gdx.Gdx;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.EntityFactory;
import java.util.List;

/**
 * Main map service.
 * Delegates to appropriate loader based on map architecture.
 */
public class MapService {
    private final MapLoader v1Loader;
    private final MapLoader v2Loader;
    
    public MapService(EntityFactory entityFactory, AssetService assetService, ConfigService configService) {
        this.v1Loader = new LegacyMapLoader(entityFactory, assetService, configService);
        this.v2Loader = new TiledMapLoader(configService);
    }
    
    public List<String> getAvailableMaps() {
        com.badlogic.gdx.files.FileHandle mapsDir = Gdx.files.internal("assets/maps");
        java.util.List<String> mapIds = new java.util.ArrayList<>();
        
        if (mapsDir.exists() && mapsDir.isDirectory()) {
            for (com.badlogic.gdx.files.FileHandle folder : mapsDir.list()) {
                if (folder.isDirectory()) {
                    boolean hasTmx = folder.child("map.tmx").exists();
                    boolean hasJson = folder.child("map.json").exists();
                    System.out.println("[MapService] Checking " + folder.name() + ": hasTmx=" + hasTmx + ", hasJson=" + hasJson);
                    if (hasTmx || hasJson) {
                        mapIds.add(folder.name());
                    }
                }
            }
        }
        return mapIds;
    }

    public MapData loadMap(String mapFolderPath) {
        if (Gdx.files.internal(mapFolderPath + "/map.tmx").exists()) {
            return v2Loader.load(mapFolderPath);
        }
        return v1Loader.load(mapFolderPath);
    }
}
