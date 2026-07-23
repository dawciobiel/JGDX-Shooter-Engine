package pl.shooter.tools.inspector;

import pl.shooter.tools.inspector.app.InspectorConfig;
import pl.shooter.tools.inspector.app.InspectorRunner;
import pl.shooter.tools.inspector.scanner.ProjectRootFinder;

import java.nio.file.Path;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {

        var projectRoot = ProjectRootFinder.find(Path.of("."));

        var config = InspectorConfig.defaults(projectRoot);

        new InspectorRunner(config)
                .run();
    }
}
