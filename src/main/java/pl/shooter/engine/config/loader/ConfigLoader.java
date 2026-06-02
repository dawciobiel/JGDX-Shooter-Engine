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

    public ConfigNode load(String path) {
        try {
            String internalPath = path.startsWith("assets/") ? path : "assets/" + path;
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
