package pl.shooter.engine.config;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.conversion.ObjectConverter;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.logging.EngineLoggers;

import java.util.Map;

/**
 * Handles mapping between night-config objects and Java POJOs.
 * Provides a bridge to Jackson for complex types when needed.
 */
public class ConfigMapper {
    private final ObjectMapper jsonMapper;
    private final ObjectConverter converter;

    public ConfigMapper(ObjectMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
        this.converter = new ObjectConverter();
    }

    /**
     * Maps a Config object to a POJO.
     */
    public <T> T map(Config config, Class<T> dataClass) {
        if (config == null) return null;

        try {
            // Use Jackson for robust mapping and instantiation
            // Night-config's valueMap() provides a clean Java Map
            return jsonMapper.convertValue(config.valueMap(), dataClass);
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
        
        if (data instanceof Config config) {
            return map(config, dataClass);
        }
        
        if (data instanceof Map) {
            return jsonMapper.convertValue(data, dataClass);
        }
        
        // Primitive or already correct type
        if (dataClass.isInstance(data)) {
            return (T) data;
        }

        return jsonMapper.convertValue(data, dataClass);
    }
}
