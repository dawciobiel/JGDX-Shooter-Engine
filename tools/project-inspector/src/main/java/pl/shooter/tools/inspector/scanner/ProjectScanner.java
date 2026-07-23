package pl.shooter.tools.inspector.scanner;

import pl.shooter.tools.inspector.model.ProjectInfo;
import pl.shooter.tools.inspector.util.PathFormat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ProjectScanner {

    private final Path projectRoot;

    public ProjectScanner(Path projectRoot) {
        this.projectRoot = projectRoot;
    }

    public ProjectInfo scan() {

        return new ProjectInfo(
            projectRoot.getFileName().toString(),
            detectRootPackage(),
            findDirectories(
                "src/main/java"
            ),
            findDirectories(
                "src/main/resources"
            ),
            findDirectories(
                "assets"
            ),
            findFiles(
                "build.gradle.kts",
                "settings.gradle.kts"
            )
        );
    }


    private String detectRootPackage() {

        Path javaRoot = projectRoot.resolve("src/main/java");

        Path enginePackage = javaRoot.resolve("pl/shooter/engine");

        if (Files.exists(enginePackage)) {
            return "pl.shooter.engine";
        }


        try (var paths = Files.walk(javaRoot)) {

            return paths
                        .filter(Files::isDirectory)
                        .map(javaRoot::relativize)
                        .map(PathFormat::toPackageName)
                        .filter(path -> path.split("\\.").length >= 2)
                        .findFirst()
                        .orElse("unknown");

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


    private List<String> findDirectories(String name) {

        Path directory = projectRoot.resolve(name);

        if (Files.exists(directory)) {
            return List.of(name);
        }

        return List.of();
    }


    private List<String> findFiles(String... names) {

        List<String> result = new ArrayList<>();

        for (String name : names) {

            if (Files.exists(projectRoot.resolve(name))) {
                result.add(name);
            }
        }

        return result;
    }
}
