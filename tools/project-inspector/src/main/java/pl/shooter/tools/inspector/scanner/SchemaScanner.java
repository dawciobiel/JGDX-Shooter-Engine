package pl.shooter.tools.inspector.scanner;

import pl.shooter.tools.inspector.util.PathFormat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SchemaScanner {

    private static final String SUFFIX = ".schema.json";

    private SchemaScanner() {
    }


    public static List<Map<String, String>> scan(Path projectRoot, Path schemaRoot) {

        if (!Files.exists(schemaRoot)) {
            return List.of();
        }


        try (var paths = Files.walk(schemaRoot)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(SUFFIX))
                    .sorted(Comparator.comparing(Path::toString))
                    .map(path -> entry(projectRoot, path))
                    .toList();

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


    private static Map<String, String> entry(Path projectRoot, Path path) {

        String fileName = path.getFileName().toString();

        String name = fileName.substring(
                0,
                fileName.length() - SUFFIX.length()
        );

        Map<String, String> entry = new LinkedHashMap<>();
        entry.put("name", name);
        entry.put("file", PathFormat.toSlashPath(projectRoot.relativize(path)));

        return entry;
    }
}
