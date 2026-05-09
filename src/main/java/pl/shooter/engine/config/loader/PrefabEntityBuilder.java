package pl.shooter.engine.config.loader;

import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.config.PrefabService;

/**
 * Generic builder for entities defined by a prefab config.
 * For now, returns the ConfigNode itself as the built result for manual processing.
 */
public class PrefabEntityBuilder implements EntityBuilder<ConfigNode> {
    private final String role;

    public PrefabEntityBuilder(String role, EntityManager entityManager, PrefabService prefabService) {
        this.role = role;
    }

    @Override
    public ConfigNode build(ConfigNode node, AssetLoader assets) {
        return node;
    }

    @Override
    public String type() {
        return role;
    }
}
