package pl.shooter.tools.inspector.generator;

import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.writer.YamlWriter;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class SystemIndexGenerator {

    private final YamlWriter writer;

    public SystemIndexGenerator() {
        this.writer = new YamlWriter();
    }


    public void generate(
        List<JavaClassInfo> classes,
        Path projectRoot
    ) {

        var systems = classes.stream()
                             .filter(c -> c.getType().equals("system"))
                             .map(c -> Map.of(
                                 "name", c.getName(),
                                 "package", c.getPackageName()
                             ))
                             .toList();


        var yamlData = Map.of(
            "systems",
            systems
        );


        writer.write(
            yamlData,
            projectRoot.resolve(
                "docs/metadata/system-index.yaml"
            )
        );


        System.out.println();
        System.out.println("Generated:");
        System.out.println(
            "docs/metadata/system-index.yaml"
        );
    }
}
