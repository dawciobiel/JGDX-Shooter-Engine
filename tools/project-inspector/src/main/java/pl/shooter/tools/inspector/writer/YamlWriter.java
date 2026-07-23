package pl.shooter.tools.inspector.writer;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class YamlWriter {

    private final Yaml yaml = new Yaml(blockStyleOptions());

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

    private static DumperOptions blockStyleOptions() {

        DumperOptions options = new DumperOptions();

        // Block style produces readable, line-oriented output that matches
        // the documented format in docs/metadata/README.md.
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setPrettyFlow(true);

        return options;
    }
}
