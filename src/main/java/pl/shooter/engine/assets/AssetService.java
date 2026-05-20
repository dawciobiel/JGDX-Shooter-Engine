package pl.shooter.engine.assets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetDescriptor;
import com.badlogic.gdx.assets.AssetErrorListener;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import pl.shooter.engine.config.models.EngineConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Professional Asset Resolver. 
 * Enforces Convention over Configuration using strict tiers:
 * 1. Map-Local (world/maps/[id]/local/)
 * 2. Shared Entities (entities/[id]/)
 * 3. Shared Resources (world/[type]/common/)
 * 4. Global Resources (ui/, audio/, etc.)
 */
public class AssetService implements AssetErrorListener {
    private final AssetManager manager;
    private final EngineConfig config;
    private String currentMapId = null;
    private String currentMapFolder = null;
    private final List<String> loadingErrors = new ArrayList<>();

    public AssetService(EngineConfig config) {
        this.manager = new AssetManager();
        this.manager.setErrorListener(this);
        this.config = config != null ? config : new EngineConfig();
    }

    @Override
    public void error(AssetDescriptor asset, Throwable throwable) {
        String msg = "[AssetManager] CRITICAL: File not found: " + asset.fileName;
        System.err.println(msg);
        if (!loadingErrors.contains(msg)) loadingErrors.add(msg);
    }

    public List<String> getLoadingErrors() { return loadingErrors; }
    
    public void setCurrentMap(String mapId, String folderPath) { 
        this.currentMapId = mapId;
        this.currentMapFolder = folderPath; 
    }
    
    public float getProgress() { return manager.getProgress(); }
    public boolean update() { return manager.update(); }

    /**
     * Resolves a path for an entity-specific asset (sprites, audio).
     * Rule: entities/[id]/[type]/[file]
     */
    public String resolveEntityAsset(String entityId, String fileName, String type) {
        if (entityId == null || fileName == null) return null;

        // 1. Map-Local override: world/maps/[map]/local/entities/[id]/[type]/[file]
        if (currentMapFolder != null) {
            String mapLocalPath = currentMapFolder + "/local/entities/" + entityId + "/" + type + "/" + fileName;
            if (Gdx.files.internal(mapLocalPath).exists()) return mapLocalPath;
        }

        // 2. Shared Entity: assets/entities/[id]/[type]/[file]
        String sharedPath = "assets/" + config.paths.entities + "/" + entityId + "/" + type + "/" + fileName;
        if (Gdx.files.internal(sharedPath).exists()) return sharedPath;

        return null;
    }

    /**
     * Resolves a UI asset (icons, crosshairs).
     * Rule: assets/ui/[id]/[file]
     */
    public String resolveUIAsset(String relativePath) {
        if (relativePath == null) return null;
        String fullPath = "assets/" + config.paths.ui + "/" + relativePath;
        if (Gdx.files.internal(fullPath).exists()) return fullPath;
        return null;
    }

    /**
     * Resolves a map asset (tilesets, backgrounds).
     * Rule: world/maps/[id]/[type]/[file]
     */
    public String resolveMapAsset(String mapId, String fileName, String type) {
        // 1. Specific to this map
        String fullPath = "assets/" + config.paths.world + "/maps/" + mapId + "/" + type + "/" + fileName;
        if (Gdx.files.internal(fullPath).exists()) return fullPath;
        
        // 2. Common fallback: world/[type]/common/
        String commonPath = "assets/" + config.paths.world + "/" + type + "/common/" + fileName;
        if (Gdx.files.internal(commonPath).exists()) return commonPath;

        return null;
    }

    /**
     * Resolves an audio asset using mirrored structure.
     * Rule: audio/[category]/maps/[mapId]/[file] or global/
     */
    public String resolveAudioPath(String fileName, String category, String mapId) {
        // 1. Map-specific audio
        if (mapId != null) {
            String mapAudioPath = "assets/audio/" + category + "/maps/" + mapId + "/" + fileName;
            if (Gdx.files.internal(mapAudioPath).exists()) return mapAudioPath;
        }
        
        // 2. Global fallback
        String globalAudioPath = "assets/audio/" + category + "/global/" + fileName;
        if (Gdx.files.internal(globalAudioPath).exists()) return globalAudioPath;

        return null;
    }

    /**
     * Legacy/Generic resolver for simple cases (shaders, fonts).
     */
    public String resolvePath(String originalPath, String assetTypeSubfolder) {
        if (originalPath == null || originalPath.isEmpty()) return null;
        if (Gdx.files.internal(originalPath).exists()) return originalPath;
        String fallback = "assets/" + originalPath;
        if (Gdx.files.internal(fallback).exists()) return fallback;
        return null;
    }

    // --- Loading Helpers ---

    public void loadTexture(String path) {
        if (path == null || path.isEmpty()) return;
        if (!manager.isLoaded(path)) manager.load(path, Texture.class);
    }

    public Texture getTexture(String path) {
        if (path == null) return null;
        if (manager.isLoaded(path)) return manager.get(path, Texture.class);
        
        // Lazy load
        if (Gdx.files.internal(path).exists()) {
            manager.load(path, Texture.class);
            manager.finishLoadingAsset(path);
            return manager.get(path, Texture.class);
        }
        return null;
    }

    // --- Atlas Helpers ---

    public void loadAtlas(String path) {
        if (path == null || path.isEmpty()) return;
        if (!manager.isLoaded(path)) manager.load(path, TextureAtlas.class);
    }

    public TextureAtlas getAtlas(String path) {
        if (path == null) return null;
        if (manager.isLoaded(path)) return manager.get(path, TextureAtlas.class);

        // Lazy load
        if (Gdx.files.internal(path).exists()) {
            manager.load(path, TextureAtlas.class);
            manager.finishLoadingAsset(path);
            return manager.get(path, TextureAtlas.class);
        }
        throw new IllegalStateException("TextureAtlas not found: " + path);
    }

    public TextureRegion getAtlasRegion(String atlasPath, String regionName) {
        TextureAtlas atlas = getAtlas(atlasPath);
        if (atlas != null) {
            TextureAtlas.AtlasRegion region = atlas.findRegion(regionName);
            if (region == null) {
                throw new IllegalStateException("Region '" + regionName + "' not found in atlas: " + atlasPath);
            }
            return region;
        }
        return null;
    }

    public void dispose() { manager.dispose(); }

    public void setCurrentMapFolder(String folder) {
        this.currentMapFolder = folder;
    }
}
