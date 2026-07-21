package pl.shooter.tools.inspector.generator;

import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.writer.YamlWriter;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class EventIndexGenerator {

    private final YamlWriter writer;

    public EventIndexGenerator() {
        this.writer = new YamlWriter();
    }


    public void generate(
        List<JavaClassInfo> classes,
        Path projectRoot
    ) {

        var events = classes.stream()
                            .filter(c -> c.getType().equals("event"))
                            .map(c -> Map.of(
                                "name", c.getName(),
                                "package", c.getPackageName()
                            ))
                            .toList();


        var yamlData = Map.of(
            "events",
            events
        );


        writer.write(
            yamlData,
            projectRoot.resolve(
                "docs/metadata/event-index.yaml"
            )
        );


        System.out.println();
        System.out.println("Generated:");
        System.out.println(
            "docs/metadata/event-index.yaml"
        );
    }
}
