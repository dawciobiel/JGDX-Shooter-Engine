package pl.shooter.tools.inspector.model;

import java.util.List;

public record ProjectModel(
        ProjectInfo projectInfo,
        List<JavaClassInfo> classes
) {
}
