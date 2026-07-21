package pl.shooter.tools.inspector.scanner;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ProjectRootFinder {

    private ProjectRootFinder() {
    }


    public static Path find(Path start) {

        Path current = start
            .toAbsolutePath()
            .normalize();


        while (current != null) {

            if (isProjectRoot(current)) {
                return current;
            }

            current = current.getParent();
        }


        throw new IllegalStateException(
            "Project root not found from: " + start
        );
    }


    private static boolean isProjectRoot(Path path) {

        return Files.exists(path.resolve(".git"))
            && Files.exists(path.resolve("settings.gradle.kts"))
            && Files.exists(path.resolve("build.gradle.kts"));
    }
}
