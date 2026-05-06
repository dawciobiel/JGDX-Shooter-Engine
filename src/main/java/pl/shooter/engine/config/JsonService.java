package pl.shooter.engine.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.deser.DeserializationProblemHandler;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.dataformat.toml.TomlMapper;
import java.io.IOException;

/**
 * Provides shared, configured JSON/TOML mappers.
 */
public class JsonService {
    private static final ObjectMapper jsonMapper = new ObjectMapper();
    private static final ObjectMapper tomlMapper = new TomlMapper();

    static {
        // Configure JSON
        jsonMapper.configure(SerializationFeature.INDENT_OUTPUT, true);
        jsonMapper.configure(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES, true);
        jsonMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);

        jsonMapper.addHandler(new DeserializationProblemHandler() {
            @Override
            public boolean handleUnknownProperty(DeserializationContext ctxt, JsonParser p, com.fasterxml.jackson.databind.JsonDeserializer<?> deser, Object beanOrClass, String propertyName) throws IOException {
                System.err.println("[JsonService] Unknown property: " + propertyName + " for class " + beanOrClass.getClass().getName());
                return super.handleUnknownProperty(ctxt, p, deser, beanOrClass, propertyName);
            }
        });

        jsonMapper.registerModule(new GdxModule());

        // Configure TOML
        tomlMapper.registerModule(new GdxModule());
    }

    public static ObjectMapper getMapper() {
        return jsonMapper;
    }

    public static ObjectMapper getTomlMapper() {
        return tomlMapper;
    }
}
