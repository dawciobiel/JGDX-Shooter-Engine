package pl.shooter.engine.config.loader;

import com.badlogic.gdx.files.FileHandle;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.json.JsonParser;

public class JsonConfigParser implements ConfigParser {
    private final JsonParser parser = new JsonParser();

    @Override
    public ConfigNode parse(FileHandle file) throws Exception {
        Config data = parser.parse(file.readString());
        return new ConfigNode(data);
    }

    @Override
    public boolean supports(String extension) {
        return "json".equalsIgnoreCase(extension);
    }
}
