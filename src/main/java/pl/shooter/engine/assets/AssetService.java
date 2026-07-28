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
import java.util.Map;

/**
 * Professional Asset Resolver. 
 * Enforces Convention over Configuration using strict tiers:
 * 1. Map-Local (world/maps/[id]/local/)
 * 2. Shared Entities (entities/[id]/)
 * 3. Shared Resources (world/[type]/common/)
 * 4. Global Resources (ui/, audio/, etc.)
 */
public class AssetService implements AssetErrorListener {

    /**
     * Maps JSON config field names to their EngineConfig path category.
     * Format: jsonKey → subfolder under assetsRoot (relative to config.paths.*)
     *
     * Audio keys: value is already a full path (e.g. "assets/audio/...") — category
     *   is used only when the path is relative (no assetsRoot prefix).
     * UI keys:    value is always a relative name (e.g. "crosshairs/image0004.png").
     */
    private static final Map<String, String> KEY_TO_CATEGORY = Map.ofEntries(
        // --- Audio fields (WeaponComponent, SoundComponent) ---
        Map.entry("shootSound",    "audio"),
        Map.entry("reloadSound",   "audio"),
        Map.entry("emptySound",    "audio"),
        Map.entry("idleSound",     "audio"),
        Map.entry("hitSound",      "audio"),
        Map.entry("deathSound",    "audio"),
        Map.entry("walkSound",     "audio"),
        Map.entry("backgroundMusic", "audio"),
        // --- UI fields (WeaponComponent) ---
        Map.entry("crosshairPath", "ui"),          // e.g. "crosshairs/image0004.png"
        Map.entry("iconPath",      "ui/icons")      // e.g. "lightning_gun.png"
    );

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
     * <p>
     * {@code fileName} may carry a relative subpath, because the global directories are organised
     * further inside (e.g. {@code "weapons/default/shoot.wav"} resolves to
     * {@code assets/audio/sfx/global/weapons/default/shoot.wav}). Passing a bare file name that
     * does not sit directly under {@code global/} silently resolves to {@code null}.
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
     * Generic resolver: tries the path as-is, then prepends assetsRoot if needed.
     * The assetTypeSubfolder parameter is accepted for API compatibility but currently
     * unused — resolution is purely existence-based.
     */
    public String resolvePath(String originalPath, String assetTypeSubfolder) {
        if (originalPath == null || originalPath.isEmpty()) return null;
        if (Gdx.files.internal(originalPath).exists()) return originalPath;
        String withRoot = config.paths.assetsRoot + "/" + originalPath;
        if (Gdx.files.internal(withRoot).exists()) return withRoot;
        return null;
    }

    /**
     * Key-driven resolver for prefab config fields.
     * Uses KEY_TO_CATEGORY to determine the correct subdirectory for a given JSON key.
     *
     * Rules:
     *  - If the value already begins with assetsRoot ("/assets/..."), it is treated
     *    as an already-resolved absolute path and verified directly.
     *  - Otherwise the full path is built as: assetsRoot / category / value
     *  - If the key is unknown, falls back to {@link #resolvePath}.
     *
     * @param jsonKey   the JSON field name (e.g. "shootSound", "crosshairPath")
     * @param value     the raw value from the config file
     * @return resolved absolute path, or null if the file was not found
     */
    public String resolveByConfigKey(String jsonKey, String value) {
        if (jsonKey == null || value == null || value.isEmpty()) return null;

        String category = KEY_TO_CATEGORY.get(jsonKey);
        if (category == null) {
            // Unknown key — fall back to generic resolver
            return resolvePath(value, null);
        }

        String root = config.paths.assetsRoot;  // e.g. "assets"

        // If value is already absolute (starts with assetsRoot/), verify and return
        if (value.startsWith(root + "/")) {
            return Gdx.files.internal(value).exists() ? value : null;
        }

        // Build: assetsRoot / category / value
        String fullPath = root + "/" + category + "/" + value;
        return Gdx.files.internal(fullPath).exists() ? fullPath : null;
    }

    // --- Loading Helpers ---

    public void loadTexture(String path) {
        if (path == null || path.isEmpty()) return;
        String resolved = resolvePath(path, "textures");
        if (resolved == null) resolved = path;
        if (!manager.isLoaded(resolved)) manager.load(resolved, Texture.class);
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
        String resolved = resolvePath(path, "sprites");
        if (resolved == null) resolved = path;
        if (!manager.isLoaded(resolved)) manager.load(resolved, TextureAtlas.class);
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
