package pl.shooter.engine.config.loader;

import com.badlogic.gdx.graphics.Texture;
import pl.shooter.engine.assets.AssetService;

import java.util.List;
import java.util.Map;

/**
 * Bridges ConfigNode data with LibGDX AssetManager via AssetService.
 */
public class AssetLoader {
    private final AssetService assetService;

    public AssetLoader(AssetService assetService) {
        this.assetService = assetService;
    }

    /**
     * Scans ConfigNode for potential asset paths and enqueues them.
     */
    public void enqueue(ConfigNode node, LoadStrategy strategy) {
        scanAndEnqueue(node.asMap(), strategy);
    }

    @SuppressWarnings("unchecked")
    private void scanAndEnqueue(Map<String, Object> data, LoadStrategy strategy) {
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            String key = entry.getKey();
            Object val = entry.getValue();

            if (val instanceof String path && isAssetKey(key)) {
                if (strategy == LoadStrategy.EAGER && assetService != null) {
                    if (path.endsWith(".atlas")) {
                        assetService.loadAtlas(path);
                    } else {
                        assetService.loadTexture(path);
                    }
                }
            } else if (val instanceof Map) {
                scanAndEnqueue((Map<String, Object>) val, strategy);
            } else if (val instanceof List) {
                for (Object item : (List<Object>) val) {
                    if (item instanceof Map) scanAndEnqueue((Map<String, Object>) item, strategy);
                }
            }
        }
    }

    private boolean isAssetKey(String key) {
        return key.toLowerCase().contains("path") || 
               key.toLowerCase().contains("texture") || 
               key.toLowerCase().contains("sound");
    }

    public AssetService getAssetService() {
        return assetService;
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String path, Class<T> type) {
        if (assetService == null) return null;
        if (type == Texture.class) {
            return (T) assetService.getTexture(path);
        }
        if (type == com.badlogic.gdx.graphics.g2d.TextureAtlas.class) {
            return (T) assetService.getAtlas(path);
        }
        return null;
    }
}
