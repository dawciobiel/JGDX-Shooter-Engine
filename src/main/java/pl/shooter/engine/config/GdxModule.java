package pl.shooter.engine.config;

import com.badlogic.gdx.graphics.Color;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.module.SimpleModule;

import java.io.IOException;

/**
 * Jackson module to support libGDX types.
 */
public class GdxModule extends SimpleModule {
    public GdxModule() {
        addSerializer(Color.class, new ColorSerializer());
        addDeserializer(Color.class, new ColorDeserializer());
    }

    private static class ColorSerializer extends JsonSerializer<Color> {
        @Override
        public void serialize(Color value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            gen.writeString("#" + value.toString());
        }
    }

    private static class ColorDeserializer extends JsonDeserializer<Color> {
        @Override
        public Color deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            String hex = p.getValueAsString();
            // Return a fresh instance so a config-model field never aliases the shared Color.WHITE constant.
            if (hex == null || hex.isEmpty()) return new Color(Color.WHITE);
            if (hex.startsWith("#")) hex = hex.substring(1);
            return Color.valueOf(hex);
        }
    }
}
