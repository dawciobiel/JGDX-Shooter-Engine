package pl.shooter.engine.config.loader;

import java.util.HashMap;
import java.util.Map;

/**
 * Caches loaded ConfigNodes.
 */
public class ConfigRegistry {
    private final Map<String, ConfigNode> cache = new HashMap<>();

    public ConfigNode getOrLoad(String path, ConfigLoader loader) {
        return cache.computeIfAbsent(path, loader::load);
    }

    public void clear() {
        cache.clear();
    }
}
