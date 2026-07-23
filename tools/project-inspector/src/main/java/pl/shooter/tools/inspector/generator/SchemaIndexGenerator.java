package pl.shooter.tools.inspector.generator;

import pl.shooter.tools.inspector.app.InspectorContext;
import pl.shooter.tools.inspector.scanner.SchemaScanner;
import pl.shooter.tools.inspector.writer.YamlWriter;

import java.util.Map;

public final class SchemaIndexGenerator implements MetadataGenerator {

    private final YamlWriter writer = new YamlWriter();

    @Override
    public void generate(InspectorContext context) {

        var schemas = SchemaScanner.scan(
                context.projectRoot(),
                context.schemaPath()
        );

        writer.write(
                Map.of(
                        "schemas",
                        schemas
                ),
                context.metadataPath()
                        .resolve("schema-index.yaml")
        );

        System.out.println();
        System.out.println("Generated:");
        System.out.println(
                context.metadataPath()
                        .resolve("schema-index.yaml")
        );
    }
}
