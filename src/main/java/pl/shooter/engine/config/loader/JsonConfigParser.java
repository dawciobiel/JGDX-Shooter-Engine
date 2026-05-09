package pl.shooter.engine.config.loader;

import com.badlogic.gdx.files.FileHandle;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.config.JsonService;

import java.util.Map;

public class JsonConfigParser implements ConfigParser {
    private final ObjectMapper mapper = JsonService.getMapper();

    @Override
    public ConfigNode parse(FileHandle file) throws Exception {
        Map<String, Object> data = mapper.readValue(file.readString(), new TypeReference<Map<String, Object>>() {});
        return new ConfigNode(data);
    }

    @Override
    public boolean supports(String extension) {
        return "json".equalsIgnoreCase(extension);
    }
}
