package pl.shooter.tools.inspector.generator;

import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.writer.YamlWriter;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class ComponentIndexGenerator {

    private final YamlWriter writer;

    public ComponentIndexGenerator() {
        this.writer = new YamlWriter();
    }


    public void generate(
        List<JavaClassInfo> classes,
        Path projectRoot
    ) {

        var components = classes.stream()
                                .filter(c -> c.getType().equals("component"))
                                .map(c -> Map.of(
                                    "name", c.getName(),
                                    "package", c.getPackageName()
                                ))
                                .toList();


        var yamlData = Map.of(
            "components",
            components
        );


        writer.write(
            yamlData,
            projectRoot.resolve(
                "docs/metadata/component-index.yaml"
            )
        );


        System.out.println();
        System.out.println("Generated:");
        System.out.println(
            "docs/metadata/component-index.yaml"
        );
    }
}
