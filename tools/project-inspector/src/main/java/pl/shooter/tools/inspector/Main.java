package pl.shooter.tools.inspector;

import pl.shooter.tools.inspector.generator.ComponentIndexGenerator;
import pl.shooter.tools.inspector.generator.EventIndexGenerator;
import pl.shooter.tools.inspector.generator.SystemIndexGenerator;
import pl.shooter.tools.inspector.model.ProjectInfo;
import pl.shooter.tools.inspector.scanner.JavaSourceScanner;
import pl.shooter.tools.inspector.scanner.ProjectRootFinder;
import pl.shooter.tools.inspector.scanner.ProjectScanner;

import java.nio.file.Path;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {

        var projectRoot = ProjectRootFinder.find(
            Path.of(".")
        );

        System.out.println("Project Inspector started");
        System.out.println();

        var scanner = new ProjectScanner(projectRoot);

        ProjectInfo info = scanner.scan();

        System.out.println("Project: " + info.name());
        System.out.println("Package: " + info.rootPackage());
        System.out.println("Sources: " + info.sourceDirectories());
        System.out.println("Resources: " + info.resourceDirectories());
        System.out.println("Assets: " + info.assetDirectories());
        System.out.println("Build files: " + info.buildFiles());


        var javaScanner = new JavaSourceScanner(
            projectRoot.resolve("src/main/java")
        );

        var classes = javaScanner.scan();

        System.out.println();
        System.out.println("Detected classes:");

        classes.stream()
               .filter(c -> !c.getType()
                              .equals("class"))
               .forEach(c ->
                   System.out.println(
                       c.getType()
                           + ": "
                           + c.getName()
                   )
               );


        var componentGenerator = new ComponentIndexGenerator();

        componentGenerator.generate(
            classes,
            projectRoot
        );

        var systemGenerator = new SystemIndexGenerator();

        systemGenerator.generate(
            classes,
            projectRoot
        );

        var eventGenerator = new EventIndexGenerator();

        eventGenerator.generate(
            classes,
            projectRoot
        );


    }
}
