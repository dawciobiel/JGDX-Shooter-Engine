package pl.shooter.tools.inspector.generator;

import pl.shooter.tools.inspector.analyzer.ComponentAnalyzer;
import pl.shooter.tools.inspector.analyzer.EventAnalyzer;
import pl.shooter.tools.inspector.analyzer.SystemAnalyzer;
import pl.shooter.tools.inspector.app.InspectorContext;
import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.model.ProjectInfo;
import pl.shooter.tools.inspector.model.ProjectModel;
import pl.shooter.tools.inspector.scanner.ConfigurationScanner;
import pl.shooter.tools.inspector.scanner.SchemaScanner;
import pl.shooter.tools.inspector.writer.JsonWriter;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ProjectMetadataGenerator implements MetadataGenerator {

    private final JsonWriter writer = new JsonWriter();

    @Override
    public void generate(InspectorContext context) {

        ProjectModel model = context.model();
        ProjectInfo info = model.projectInfo();

        Map<String, Object> project = new LinkedHashMap<>();
        project.put("name", info.name());
        project.put("rootPackage", info.rootPackage());
        project.put("sourceDirectories", info.sourceDirectories());
        project.put("resourceDirectories", info.resourceDirectories());
        project.put("assetDirectories", info.assetDirectories());
        project.put("buildFiles", info.buildFiles());

        long packages = model.classes().stream()
                .map(JavaClassInfo::getPackageName)
                .filter(pkg -> pkg != null && !pkg.isBlank())
                .distinct()
                .count();

        Map<String, Object> statistics = new LinkedHashMap<>();
        statistics.put("classes", model.classes().size());
        statistics.put("components", new ComponentAnalyzer(model).analyze().size());
        statistics.put("systems", new SystemAnalyzer(model).analyze().size());
        statistics.put("events", new EventAnalyzer(model).analyze().size());
        statistics.put("packages", packages);
        statistics.put("configurations",
                ConfigurationScanner.scan(context.projectRoot()).size());
        statistics.put("schemas",
                SchemaScanner.scan(context.projectRoot(), context.schemaPath()).size());

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("project", project);
        metadata.put("statistics", statistics);

        writer.write(
                metadata,
                context.metadataPath().resolve("project-metadata.json")
        );

        System.out.println();
        System.out.println("Generated:");
        System.out.println(
                context.metadataPath().resolve("project-metadata.json")
        );
    }
}
