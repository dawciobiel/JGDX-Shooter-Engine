package pl.shooter.engine.config.loader;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry of builders for different entity types.
 */
public class EntityBuilderRegistry {
    private final Map<String, EntityBuilder<?>> builders = new HashMap<>();

    public void register(EntityBuilder<?> builder) {
        builders.put(builder.type().toUpperCase(), builder);
    }

    public <T> T build(ConfigNode node, AssetLoader assets) {
        return build(node, assets, null);
    }

    @SuppressWarnings("unchecked")
    public <T> T build(ConfigNode node, AssetLoader assets, Map<String, Object> componentOverrides) {
        String type = node.getString("type", "UNKNOWN").toUpperCase();
        EntityBuilder<?> builder = builders.get(type);

        if (builder == null) {
            throw new RuntimeException("No builder registered for entity type: " + type);
        }

        return (T) builder.build(node, assets, componentOverrides);
    }
}
