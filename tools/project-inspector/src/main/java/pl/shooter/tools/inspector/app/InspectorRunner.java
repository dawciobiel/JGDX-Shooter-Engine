package pl.shooter.tools.inspector.app;

import pl.shooter.tools.inspector.analyzer.ComponentAnalyzer;
import pl.shooter.tools.inspector.analyzer.EventAnalyzer;
import pl.shooter.tools.inspector.analyzer.SystemAnalyzer;
import pl.shooter.tools.inspector.generator.ConfigurationIndexGenerator;
import pl.shooter.tools.inspector.generator.IndexGenerator;
import pl.shooter.tools.inspector.generator.MetadataGenerator;
import pl.shooter.tools.inspector.generator.PackageIndexGenerator;
import pl.shooter.tools.inspector.generator.ProjectMetadataGenerator;
import pl.shooter.tools.inspector.generator.SchemaIndexGenerator;
import pl.shooter.tools.inspector.model.ProjectModel;
import pl.shooter.tools.inspector.scanner.JavaSourceScanner;
import pl.shooter.tools.inspector.scanner.ProjectScanner;

import java.util.List;

public final class InspectorRunner {

    private final InspectorConfig config;

    public InspectorRunner(InspectorConfig config) {
        this.config = config;
    }

    public void run() {

        System.out.println("Project Inspector started");
        System.out.println();

        var projectInfo = new ProjectScanner(
                config.projectRoot()
        ).scan();

        var classes = new JavaSourceScanner(
                config.sourcePath()
        ).scan();

        var model = new ProjectModel(
                projectInfo,
                classes
        );

        var context = new InspectorContext(
                config,
                model
        );

        System.out.println("Project: " + model.projectInfo().name());
        System.out.println("Package: " + model.projectInfo().rootPackage());
        System.out.println();

        List<MetadataGenerator> generators = List.of(
                new IndexGenerator(
                        "components",
                        "component-index.yaml",
                        m -> new ComponentAnalyzer(m).analyze()
                ),
                new IndexGenerator(
                        "systems",
                        "system-index.yaml",
                        m -> new SystemAnalyzer(m).analyze()
                ),
                new IndexGenerator(
                        "events",
                        "event-index.yaml",
                        m -> new EventAnalyzer(m).analyze()
                ),
                new PackageIndexGenerator(),
                new ConfigurationIndexGenerator(),
                new SchemaIndexGenerator(),
                new ProjectMetadataGenerator()
        );

        generators.forEach(generator -> generator.generate(context));
    }
}
