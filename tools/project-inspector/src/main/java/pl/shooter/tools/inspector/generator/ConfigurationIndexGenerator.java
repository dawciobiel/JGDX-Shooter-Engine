package pl.shooter.tools.inspector.generator;

import pl.shooter.tools.inspector.writer.YamlWriter;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class ConfigurationIndexGenerator {

    private final YamlWriter writer;

    public ConfigurationIndexGenerator() {
        this.writer = new YamlWriter();
    }

    public void generate(
            List<Path> files,
            Path projectRoot) {

        var configurations = files.stream()
                .map(file -> Map.of(
                        "file",
                        projectRoot
                                .relativize(file)
                                .toString(),

                        "type",
                        detectType(file)))
                .toList();

        writer.write(
                Map.of(
                        "configurations",
                        configurations),
                projectRoot.resolve(
                        "docs/metadata/configuration-index.yaml"));

        System.out.println();
        System.out.println("Generated:");
        System.out.println(
                "docs/metadata/configuration-index.yaml");
    }

    private String detectType(Path file) {

        String name = file.toString();

        if (name.endsWith(".toml")) {
            return "toml";
        }

        if (name.endsWith(".json")) {
            return "json";
        }

        if (name.endsWith(".yaml")
                || name.endsWith(".yml")) {
            return "yaml";
        }

        return "unknown";
    }
}
