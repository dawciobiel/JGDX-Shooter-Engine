package pl.shooter.tools.inspector.analyzer;

import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.model.ProjectModel;

import java.util.List;

public final class SystemAnalyzer extends ClassAnalyzer {

    public SystemAnalyzer(ProjectModel model) {
        super(model);
    }

    public List<JavaClassInfo> analyze() {
        return byType("system");
    }

}
