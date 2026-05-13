package pl.shooter.engine.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.file.FileConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.electronwill.nightconfig.json.JsonFormat;
import java.io.IOException;

/**
 * Provides shared, configured JSON/TOML mappers and night-config formats.
 */
public class JsonService {
    private static final ObjectMapper jsonMapper = new ObjectMapper();

    static {
        // Configure JSON
        jsonMapper.configure(SerializationFeature.INDENT_OUTPUT, true);
        jsonMapper.configure(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES, true);
        jsonMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false); // Changed to false for better flexibility during migration

        jsonMapper.registerModule(new GdxModule());
    }

    public static ObjectMapper getMapper() {
        return jsonMapper;
    }

    public static TomlFormat getTomlFormat() {
        return TomlFormat.instance();
    }

    public static JsonFormat getJsonFormat() {
        return JsonFormat.minimalInstance();
    }
}
