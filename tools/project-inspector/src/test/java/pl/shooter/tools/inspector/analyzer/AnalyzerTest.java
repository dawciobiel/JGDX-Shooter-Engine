package pl.shooter.tools.inspector.analyzer;

import org.junit.jupiter.api.Test;
import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.model.ProjectInfo;
import pl.shooter.tools.inspector.model.ProjectModel;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnalyzerTest {

    private static final ProjectModel MODEL = new ProjectModel(
            new ProjectInfo("t", "p", List.of(), List.of(), List.of(), List.of()),
            List.of(
                    new JavaClassInfo("HealthComponent", "pkg", "component"),
                    new JavaClassInfo("CombatSystem", "pkg", "system"),
                    new JavaClassInfo("ShootEvent", "pkg", "event"),
                    new JavaClassInfo("Foo", "pkg", "class")
            )
    );

    @Test
    void componentAnalyzerReturnsOnlyComponents() {
        assertEquals(
                List.of("HealthComponent"),
                new ComponentAnalyzer(MODEL).analyze().stream()
                        .map(JavaClassInfo::getName).toList()
        );
    }

    @Test
    void systemAnalyzerReturnsOnlySystems() {
        assertEquals(
                List.of("CombatSystem"),
                new SystemAnalyzer(MODEL).analyze().stream()
                        .map(JavaClassInfo::getName).toList()
        );
    }

    @Test
    void eventAnalyzerReturnsOnlyEvents() {
        assertEquals(
                List.of("ShootEvent"),
                new EventAnalyzer(MODEL).analyze().stream()
                        .map(JavaClassInfo::getName).toList()
        );
    }
}
