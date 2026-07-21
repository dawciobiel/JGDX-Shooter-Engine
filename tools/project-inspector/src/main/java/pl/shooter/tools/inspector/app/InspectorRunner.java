package pl.shooter.tools.inspector.app;

import pl.shooter.tools.inspector.generator.ConfigurationIndexGenerator;
import pl.shooter.tools.inspector.generator.IndexGenerator;
import pl.shooter.tools.inspector.generator.PackageIndexGenerator;
import pl.shooter.tools.inspector.model.ProjectInfo;
import pl.shooter.tools.inspector.scanner.ConfigurationScanner;
import pl.shooter.tools.inspector.scanner.JavaSourceScanner;
import pl.shooter.tools.inspector.scanner.ProjectScanner;

public final class InspectorRunner {

    private final InspectorConfig config;

    public InspectorRunner(InspectorConfig config) {
        this.config = config;
    }

    public void run() {

        System.out.println("Project Inspector started");
        System.out.println();

        ProjectInfo info = new ProjectScanner(config.projectRoot())
                .scan();

        System.out.println("Project: " + info.name());
        System.out.println("Package: " + info.rootPackage());

        var classes = new JavaSourceScanner(config.sourcePath())
                .scan();

        var indexGenerator = new IndexGenerator();

        indexGenerator.generate(
                classes,
                "component",
                "components",
                config.metadataPath()
                        .resolve("component-index.yaml"));

        indexGenerator.generate(
                classes,
                "system",
                "systems",
                config.metadataPath()
                        .resolve("system-index.yaml"));

        indexGenerator.generate(
                classes,
                "event",
                "events",
                config.metadataPath()
                        .resolve("event-index.yaml"));

        new PackageIndexGenerator()
                .generate(
                        classes,
                        config.metadataPath()
                                .resolve("package-index.yaml"));

        new ConfigurationIndexGenerator()
                .generate(
                        ConfigurationScanner.scan(config.projectRoot()),
                        config.projectRoot());
    }
}
