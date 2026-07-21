package pl.shooter.tools.inspector.generator;

import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.writer.YamlWriter;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class IndexGenerator {

    private final YamlWriter writer;

    public IndexGenerator() {
        this.writer = new YamlWriter();
    }


    public void generate(
        List<JavaClassInfo> classes,
        String type,
        String yamlRootName,
        Path output
    ) {

        var entries = classes.stream()
                             .filter(c -> c.getType().equals(type))
                             .map(c -> Map.of(
                                 "name", c.getName(),
                                 "package", c.getPackageName()
                             ))
                             .toList();


        var yamlData = Map.of(
            yamlRootName,
            entries
        );


        writer.write(
            yamlData,
            output
        );


        System.out.println();
        System.out.println("Generated:");
        System.out.println(output);
    }
}
