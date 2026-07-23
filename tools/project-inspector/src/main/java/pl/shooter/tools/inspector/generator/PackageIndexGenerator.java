package pl.shooter.tools.inspector.generator;

import pl.shooter.tools.inspector.app.InspectorContext;
import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.writer.YamlWriter;

import java.util.Map;

public final class PackageIndexGenerator implements MetadataGenerator {

    private final YamlWriter writer = new YamlWriter();

    @Override
    public void generate(InspectorContext context) {

        var packages = context.model()
                              .classes()
                              .stream()
                              .map(JavaClassInfo::getPackageName)
                              .filter(pkg -> pkg != null && !pkg.isBlank())
                              .distinct()
                              .sorted()
                              .toList();

        writer.write(
                Map.of(
                        "packages",
                        packages
                ),
                context.metadataPath()
                       .resolve("package-index.yaml")
        );

        System.out.println();
        System.out.println("Generated:");
        System.out.println(
                context.metadataPath()
                       .resolve("package-index.yaml")
        );
    }
}
