package pl.shooter.tools.inspector.scanner;

import pl.shooter.tools.inspector.util.PathFormat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class ConfigurationScanner {

    private ConfigurationScanner() {
    }


    public static List<String> scan(Path projectRoot) {

        Path configRoot = projectRoot.resolve(
                "assets/data/configs"
        );

        if (!Files.exists(configRoot)) {
            return List.of();
        }


        try (var paths = Files.walk(configRoot)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(ConfigurationScanner::isConfigFile)
                    .map(path -> PathFormat.toSlashPath(projectRoot.relativize(path)))
                    .sorted()
                    .toList();

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


    private static boolean isConfigFile(Path path) {

        String name = path.toString();

        return name.endsWith(".toml")
                || name.endsWith(".json")
                || name.endsWith(".yaml")
                || name.endsWith(".yml");
    }
}
