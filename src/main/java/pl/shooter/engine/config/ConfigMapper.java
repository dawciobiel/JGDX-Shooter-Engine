package pl.shooter.engine.config;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.conversion.ObjectConverter;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.logging.EngineLoggers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles mapping between night-config objects and Java POJOs.
 * Provides a bridge to Jackson for complex types when needed.
 */
public class ConfigMapper {
    private final ObjectMapper jsonMapper;

    public ConfigMapper(ObjectMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    /**
     * Maps a Config object to a POJO.
     */
    public <T> T map(Config config, Class<T> dataClass) {
        if (config == null) return null;

        try {
            // Recursive unwrap to ensure nested Config objects become plain Maps
            Map<String, Object> plainMap = (Map<String, Object>) unwrap(config);
            return jsonMapper.convertValue(plainMap, dataClass);
        } catch (Exception e) {
            EngineLoggers.ENGINE.error("Mapping failed for {}: {}", 
                dataClass.getSimpleName(), e.getMessage());
            return null;
        }
    }

    /**
     * Maps a Map (often from Config.get()) to a POJO.
     */
    @SuppressWarnings("unchecked")
    public <T> T map(Object data, Class<T> dataClass) {
        if (data == null) return null;
        
        Object unwrapped = unwrap(data);
        
        if (dataClass.isInstance(unwrapped)) {
            return (T) unwrapped;
        }

        return jsonMapper.convertValue(unwrapped, dataClass);
    }

    /**
     * Recursively converts night-config Config objects to plain Java Maps.
     */
    private Object unwrap(Object value) {
        if (value == null) return null;
        
        // Handle night-config's special NullObject
        if (value.getClass().getName().contains("NullObject")) {
            return null;
        }

        if (value instanceof Config c) {
            Map<String, Object> map = new HashMap<>();
            for (Map.Entry<String, Object> entry : c.valueMap().entrySet()) {
                map.put(entry.getKey(), unwrap(entry.getValue()));
            }
            return map;
        }
        if (value instanceof List<?> list) {
            List<Object> unwrappedList = new ArrayList<>();
            for (Object item : list) {
                unwrappedList.add(unwrap(item));
            }
            return unwrappedList;
        }
        return value;
    }
}
