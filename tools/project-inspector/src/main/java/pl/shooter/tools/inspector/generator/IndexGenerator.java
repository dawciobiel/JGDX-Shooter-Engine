package pl.shooter.tools.inspector.generator;

import pl.shooter.tools.inspector.app.InspectorContext;
import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.model.ProjectModel;
import pl.shooter.tools.inspector.writer.YamlWriter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class IndexGenerator implements MetadataGenerator {

    private final String rootName;
    private final String outputFile;
    private final Function<ProjectModel, List<JavaClassInfo>> selector;

    private final YamlWriter writer = new YamlWriter();

    public IndexGenerator(
            String rootName,
            String outputFile,
            Function<ProjectModel, List<JavaClassInfo>> selector
    ) {
        this.rootName = rootName;
        this.outputFile = outputFile;
        this.selector = selector;
    }

    @Override
    public void generate(InspectorContext context) {

        List<JavaClassInfo> classes = selector.apply(context.model());

        List<Map<String, String>> entries = classes.stream()
                .map(c -> {
                    Map<String, String> entry = new LinkedHashMap<>();
                    entry.put("name", c.getName());
                    entry.put("package", c.getPackageName());
                    return entry;
                })
                .toList();

        writer.write(
                Map.of(rootName, entries),
                context.metadataPath().resolve(outputFile)
        );

        System.out.println();
        System.out.println("Generated:");
        System.out.println(context.metadataPath().resolve(outputFile));
    }
}
