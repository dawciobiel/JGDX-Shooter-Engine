package pl.shooter.engine.config.loader;

/**
 * Interface for converting ConfigNode to concrete Java objects.
 */
public interface EntityBuilder<T> {
    T build(ConfigNode node, AssetLoader assets);
    String type();
}
