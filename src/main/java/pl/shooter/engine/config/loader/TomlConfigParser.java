package pl.shooter.engine.config.loader;

import com.badlogic.gdx.files.FileHandle;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.config.JsonService;

import java.util.Map;

public class TomlConfigParser implements ConfigParser {
    private final ObjectMapper mapper = JsonService.getTomlMapper();

    @Override
    public ConfigNode parse(FileHandle file) throws Exception {
        Map<String, Object> data = mapper.readValue(file.readString(), new TypeReference<Map<String, Object>>() {});
        return new ConfigNode(data);
    }

    @Override
    public boolean supports(String extension) {
        return "toml".equalsIgnoreCase(extension);
    }
}
