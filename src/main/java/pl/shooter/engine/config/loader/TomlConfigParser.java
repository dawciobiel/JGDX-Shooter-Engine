package pl.shooter.engine.config.loader;

import com.badlogic.gdx.files.FileHandle;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlParser;
import pl.shooter.engine.logging.EngineLoggers;

public class TomlConfigParser implements ConfigParser {
    private final TomlParser parser = new TomlParser();

    @Override
    public ConfigNode parse(FileHandle file) throws Exception {
        EngineLoggers.ENGINE.debug("Parsing TOML file using night-config: {}", file.path());
        Config data = parser.parse(file.readString());
        return new ConfigNode(data);
    }

    @Override
    public boolean supports(String extension) {
        return "toml".equalsIgnoreCase(extension);
    }
}
