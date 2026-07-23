package pl.shooter.tools.inspector.generator;

import pl.shooter.tools.inspector.app.InspectorContext;
import pl.shooter.tools.inspector.scanner.ConfigurationScanner;
import pl.shooter.tools.inspector.writer.YamlWriter;

import java.util.Map;

public final class ConfigurationIndexGenerator implements MetadataGenerator {

    private final YamlWriter writer = new YamlWriter();

    @Override
    public void generate(InspectorContext context) {

        var configurations =
                ConfigurationScanner.scan(
                        context.projectRoot()
                );

        writer.write(
                Map.of(
                        "configurations",
                        configurations
                ),
                context.metadataPath()
                        .resolve("configuration-index.yaml")
        );

        System.out.println();
        System.out.println("Generated:");
        System.out.println(
                context.metadataPath()
                        .resolve("configuration-index.yaml")
        );
    }
}
