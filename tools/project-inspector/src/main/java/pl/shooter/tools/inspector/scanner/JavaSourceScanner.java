package pl.shooter.tools.inspector.scanner;

import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.util.PathFormat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class JavaSourceScanner {

    private final Path sourceRoot;

    public JavaSourceScanner(Path sourceRoot) {
        this.sourceRoot = sourceRoot;
    }

    public List<JavaClassInfo> scan() {

        List<JavaClassInfo> result = new ArrayList<>();

        try (var paths = Files.walk(sourceRoot)) {

            paths.filter(path -> path.toString().endsWith(".java"))
                    .forEach(path -> result.add(analyze(path)));

        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        // Sort for deterministic output regardless of filesystem walk order.
        result.sort(
                Comparator.comparing(JavaClassInfo::getPackageName)
                        .thenComparing(JavaClassInfo::getName)
        );

        return result;
    }

    private JavaClassInfo analyze(Path file) {

        String className = file
                .getFileName()
                .toString()
                .replace(".java", "");

        String packageName = PathFormat.toPackageName(
                sourceRoot.relativize(file.getParent()));

        String type = detectType(className);

        return new JavaClassInfo(
                className,
                packageName,
                type);
    }

    private String detectType(String className) {

        if (className.endsWith("Component")) {
            return "component";
        }

        if (className.endsWith("System")) {
            return "system";
        }

        if (className.endsWith("Event")) {
            return "event";
        }

        return "class";
    }
}
