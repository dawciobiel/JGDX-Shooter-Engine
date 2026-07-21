package pl.shooter.tools.inspector.writer;

import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class YamlWriter {

    private final Yaml yaml = new Yaml();

    public void write(Object data, Path output) {

        try {
            Files.createDirectories(output.getParent());

            Files.writeString(
                output,
                yaml.dump(data)
            );

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
