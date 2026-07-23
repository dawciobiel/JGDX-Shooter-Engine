package pl.shooter.tools.inspector.scanner;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pl.shooter.tools.inspector.model.JavaClassInfo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JavaSourceScannerTest {

    @Test
    void detectsTypeByClassNameSuffix(@TempDir Path sourceRoot) throws IOException {

        writeClass(sourceRoot, "pl/shooter/engine/ecs/components", "HealthComponent");
        writeClass(sourceRoot, "pl/shooter/engine/ecs/systems", "CombatSystem");
        writeClass(sourceRoot, "pl/shooter/engine/events", "ShootEvent");
        writeClass(sourceRoot, "pl/shooter/engine", "Foo");

        List<JavaClassInfo> classes = new JavaSourceScanner(sourceRoot).scan();

        assertEquals(
                List.of("class", "component", "system", "event"),
                classes.stream().map(JavaClassInfo::getType).toList(),
                "type detection should follow the package-then-name sort order"
        );
    }

    @Test
    void sortsDeterministicallyByPackageThenName(@TempDir Path sourceRoot) throws IOException {

        writeClass(sourceRoot, "pl/shooter/engine/events", "ShootEvent");
        writeClass(sourceRoot, "pl/shooter/engine", "Foo");
        writeClass(sourceRoot, "pl/shooter/engine/ecs/systems", "CombatSystem");
        writeClass(sourceRoot, "pl/shooter/engine/ecs/components", "HealthComponent");

        List<JavaClassInfo> classes = new JavaSourceScanner(sourceRoot).scan();

        assertEquals(
                List.of("Foo", "HealthComponent", "CombatSystem", "ShootEvent"),
                classes.stream().map(JavaClassInfo::getName).toList()
        );
        assertEquals(
                "pl.shooter.engine.ecs.components",
                classes.get(1).getPackageName()
        );
    }

    private static void writeClass(Path sourceRoot, String pkg, String name) throws IOException {

        Path dir = sourceRoot.resolve(pkg);
        Files.createDirectories(dir);
        Files.writeString(
                dir.resolve(name + ".java"),
                "package " + pkg.replace('/', '.') + "; class " + name + " {}"
        );
    }
}
