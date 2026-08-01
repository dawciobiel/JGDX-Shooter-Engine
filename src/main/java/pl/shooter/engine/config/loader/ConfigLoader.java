package pl.shooter.engine.config.loader;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import pl.shooter.engine.logging.EngineLoggers;

import java.util.*;

/**
 * Orchestrates file loading and parsing.
 */
public class ConfigLoader {
    private final List<ConfigParser> parsers = new ArrayList<>();

    public ConfigLoader() {
        parsers.add(new JsonConfigParser());
        parsers.add(new TomlConfigParser());
    }

    /**
     * Loads and parses one config file.
     * <p>
     * The path is a full path from the repository root, starting with {@code assets/} — the same rule
     * asset references follow. It used to accept either form and prepend {@code assets/} when it was
     * missing, which meant a config path could be written two ways and neither was wrong, so both
     * appeared: 280 references in the data and eight literals in Java were relative while nine were
     * not. {@code AssetReferenceConsistencyTest} now fails the build on a relative one.
     * <p>
     * A relative path is reported and rejected rather than repaired, for the same reason
     * {@code AssetService.resolvePath} rejects one: repairing it is what allowed two forms to coexist.
     */
    public ConfigNode load(String path) {
        try {
            if (path != null && !path.startsWith("assets/")) {
                EngineLoggers.ENGINE.error("Config path is not a full path from the repository root: {}", path);
                throw new RuntimeException("Config path must start with \"assets/\": " + path);
            }
            String internalPath = path;
            FileHandle handle;

            if (Gdx.files != null) {
                handle = Gdx.files.internal(internalPath);
            } else {
                // Fallback for pre-initialization (DesktopLauncher)
                handle = new FileHandle(new java.io.File(internalPath));
            }

            if (!handle.exists()) {
                String absolute = handle.file().getAbsolutePath();
                EngineLoggers.ENGINE.error("Config file not found. Path: {}, Absolute path: {}", internalPath, absolute);
                throw new RuntimeException("Config file not found: " + internalPath);
            }

            String ext = handle.extension();
            ConfigParser parser = parsers.stream()
                                         .filter(p -> p.supports(ext))
                                         .findFirst()
                                         .orElseThrow(() -> new RuntimeException("Unsupported config format: " + ext));

            ConfigNode node = parser.parse(handle);
            node.setPath(path);
            return node;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load config: " + path, e);
        }
    }
}
