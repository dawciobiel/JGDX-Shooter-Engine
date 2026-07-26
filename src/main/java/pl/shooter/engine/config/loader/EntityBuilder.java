package pl.shooter.engine.config.loader;

import java.util.Map;

/**
 * Interface for converting ConfigNode to concrete Java objects.
 */
public interface EntityBuilder<T> {
    T build(ConfigNode node, AssetLoader assets);

    /**
     * Builds with per-instance component overrides (component alias &rarr; field values)
     * deep-merged on top of the prefab. Builders that do not support overrides ignore them.
     */
    default T build(ConfigNode node, AssetLoader assets, Map<String, Object> componentOverrides) {
        return build(node, assets);
    }

    String type();
}
