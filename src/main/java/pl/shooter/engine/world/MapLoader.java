package pl.shooter.engine.world;

/**
 * Kontrakt dla wszystkich ładowarek map.
 */
public interface MapLoader {
    MapData load(String mapFolderPath);
}
