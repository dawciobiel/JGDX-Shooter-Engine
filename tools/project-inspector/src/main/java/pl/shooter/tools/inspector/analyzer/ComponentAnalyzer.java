package pl.shooter.tools.inspector.analyzer;

import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.model.ProjectModel;

import java.util.List;

public final class ComponentAnalyzer extends ClassAnalyzer {

    public ComponentAnalyzer(ProjectModel model) {
        super(model);
    }

    public List<JavaClassInfo> analyze() {
        return byType("component");
    }

}
