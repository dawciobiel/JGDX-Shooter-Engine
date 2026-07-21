package pl.shooter.tools.inspector.generator;

import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.writer.YamlWriter;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class PackageIndexGenerator {

    private final YamlWriter writer;

    public PackageIndexGenerator() {
        this.writer = new YamlWriter();
    }


    public void generate(
        List<JavaClassInfo> classes,
        Path output
    ) {

        var packages = classes.stream()
                              .map(JavaClassInfo::getPackageName)
                              .filter(pkg -> pkg != null && !pkg.isBlank())
                              .distinct()
                              .sorted()
                              .toList();


        var yamlData = Map.of(
            "packages",
            packages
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
