package pl.shooter.engine.assets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetDescriptor;
import com.badlogic.gdx.assets.AssetErrorListener;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import pl.shooter.engine.config.models.EngineConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Strict Asset Resolver. 
 * Only checks explicitly defined locations (Map-Local then Global).
 * Provides detailed debug output for missing files.
 */
public class AssetService implements AssetErrorListener {
    private final AssetManager manager;
    private final EngineConfig config;
    private String currentMapFolder = null;
    private final List<String> loadingErrors = new ArrayList<>();

    public AssetService(EngineConfig config) {
        this.manager = new AssetManager();
        this.manager.setErrorListener(this);
        this.config = config != null ? config : new EngineConfig();
    }

    @Override
    public void error(AssetDescriptor asset, Throwable throwable) {
        String msg = "[AssetManager] CRITICAL: File not found in internal storage: " + asset.fileName;
        System.err.println(msg);
        if (!loadingErrors.contains(msg)) loadingErrors.add(msg);
    }

    public List<String> getLoadingErrors() { return loadingErrors; }
    public void setCurrentMapFolder(String folderPath) { this.currentMapFolder = folderPath; }
    public float getProgress() { return manager.getProgress(); }
    public boolean update() { return manager.update(); }

    public void loadTexture(String path) {
        if (path == null || path.isEmpty()) return;
        String resolved = resolvePath(path, "textures");
        if (resolved != null) {
            if (!manager.isLoaded(resolved)) manager.load(resolved, Texture.class);
        } else {
            // Error already logged by resolvePath
        }
    }

    public void loadAtlas(String path) {
        if (path == null || path.isEmpty()) return;
        String resolved = resolvePath(path, "textures");
        if (resolved != null) {
            if (!manager.isLoaded(resolved)) manager.load(resolved, TextureAtlas.class);
        }
    }

    /**
     * Strict path resolution. Checks only MapLocal and Global folders for entities.
     * Fallback to 'assets/' allowed only for global UI/fonts/etc.
     */
    public String resolvePath(String originalPath, String assetTypeSubfolder) {
        if (originalPath == null || originalPath.isEmpty() || originalPath.equals("null")) return null;

        // Path is like "ui/icons/weapon_pistol.png"
        String cleanPath = originalPath.replace("assets/", "").replace("global/", "").replace("local/", "");

        // 1. Try Map Local (if we are loading an entity asset)
        if (currentMapFolder != null && assetTypeSubfolder != null) {
             String mapPath = currentMapFolder + "/local/entities/" + originalPath;
             if (Gdx.files.internal(mapPath).exists()) return mapPath;
        }

        // 2. Try Shared Entities (Global)
        String sharedEntityPath = "assets/shared/entities/" + originalPath;
        if (Gdx.files.internal(sharedEntityPath).exists()) return sharedEntityPath;

        // 3. Try Shared Textures/Assets (Global)
        String sharedAssetsPath = "assets/shared/" + assetTypeSubfolder + "/" + cleanPath;
        if (Gdx.files.internal(sharedAssetsPath).exists()) return sharedAssetsPath;
        
        // 4. Fallback for global UI, fonts, etc.
        if (Gdx.files.internal(originalPath).exists()) return originalPath;

        // FAILED
        System.err.println("[AssetService] ERROR: Could not find " + assetTypeSubfolder + ": " + originalPath);
        
        String err = "MISSING: " + originalPath;
        if (!loadingErrors.contains(err)) loadingErrors.add(err);
        
        return null;
    }

    public Texture getTexture(String path) {
        if (path == null) return null;
        if (manager.isLoaded(path)) return manager.get(path, Texture.class);
        
        String resolved = resolvePath(path, "textures");
        if (resolved == null) return null;
        
        if (manager.isLoaded(resolved)) {
            return manager.get(resolved, Texture.class);
        } else {
            // Lazy load synchronously if not already loaded
            manager.load(resolved, Texture.class);
            manager.finishLoadingAsset(resolved);
            return manager.get(resolved, Texture.class);
        }
    }

    public TextureAtlas getAtlas(String path) {
        if (path == null) return null;
        if (manager.isLoaded(path)) return manager.get(path, TextureAtlas.class);
        
        String resolved = resolvePath(path, "textures");
        if (resolved == null) return null;
        
        if (manager.isLoaded(resolved)) {
            return manager.get(resolved, TextureAtlas.class);
        } else {
            // Lazy load synchronously if not already loaded
            manager.load(resolved, TextureAtlas.class);
            manager.finishLoadingAsset(resolved);
            return manager.get(resolved, TextureAtlas.class);
        }
    }

    public void dispose() { manager.dispose(); }
}
