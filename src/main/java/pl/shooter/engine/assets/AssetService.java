package pl.shooter.engine.assets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetDescriptor;
import com.badlogic.gdx.assets.AssetErrorListener;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.logging.EngineLoggers;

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
    
    public float getProgress() { return manager.getProgress(); }
    public boolean update() { return manager.update(); }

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
     * The one asset resolver: a reference must already be a full path from the repository root, and
     * this checks that the file is there.
     * <p>
     * It replaced three rules that differed by which prefix they guessed — this one tried the value
     * as given and then with {@code assets/} prepended, {@code resolveUIAsset} always prepended
     * {@code assets/ui/}, and {@code resolveByConfigKey} picked a directory from a table keyed by JSON
     * field name. Three rules meant a reference could not be read without knowing which key it sat
     * under, and half the call sites carried their own {@code "icons/" +} fallbacks to paper over the
     * difference. Every reference in the configuration now starts with {@code assets/};
     * {@code AssetReferenceConsistencyTest} fails the build if one does not.
     * <p>
     * A relative path is reported rather than repaired: guessing is what this replaced.
     */
    public String resolvePath(String path) {
        if (path == null || path.isEmpty()) return null;
        if (!path.startsWith("assets/")) {
            EngineLoggers.ASSET.warn("Asset reference is not a full path and will not be resolved: {}", path);
            return null;
        }
        return Gdx.files.internal(path).exists() ? path : null;
    }


    // --- Loading Helpers ---

    public void loadTexture(String path) {
        if (path == null || path.isEmpty()) return;
        String resolved = resolvePath(path);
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
        String resolved = resolvePath(path);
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

}
