package pl.shooter.tools.inspector.writer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class JsonWriter {

    private final ObjectMapper mapper = createMapper();

    public void write(Object data, Path output) {

        try {
            Files.createDirectories(output.getParent());

            Files.writeString(
                output,
                mapper.writeValueAsString(data) + System.lineSeparator()
            );

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static ObjectMapper createMapper() {

        ObjectMapper mapper = new ObjectMapper();

        // Pretty, stable output. Insertion-ordered maps (LinkedHashMap) keep
        // the field order deterministic across runs.
        mapper.enable(SerializationFeature.INDENT_OUTPUT);

        return mapper;
    }
}
