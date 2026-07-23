package pl.shooter.tools.inspector.analyzer;

import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.model.ProjectModel;

import java.util.List;

public abstract class ClassAnalyzer {

    protected final ProjectModel model;

    protected ClassAnalyzer(ProjectModel model) {
        this.model = model;
    }

    protected List<JavaClassInfo> byType(String type) {
        return model.classes()
                .stream()
                .filter(c -> type.equals(c.getType()))
                .toList();
    }

}
