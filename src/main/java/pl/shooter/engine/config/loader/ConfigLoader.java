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
            FileHandle handle = Gdx.files.internal(internalPath);
            if (!handle.exists()) {
                String absolute = handle.file().getAbsolutePath();
                EngineLoggers.ENGINE.error("Config file not found. Internal path: {}, Absolute path: {}", internalPath, absolute);
                throw new RuntimeException("Config file not found: " + internalPath);
            }

            String ext = handle.extension();
            ConfigParser parser = parsers.stream()
                    .filter(p -> p.supports(ext))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Unsupported config format: " + ext));

            return parser.parse(handle);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load config: " + path, e);
        }
    }
}
