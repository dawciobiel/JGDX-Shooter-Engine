package pl.shooter.tools.inspector.analyzer;

import pl.shooter.tools.inspector.model.JavaClassInfo;
import pl.shooter.tools.inspector.model.ProjectModel;

import java.util.List;

public final class EventAnalyzer extends ClassAnalyzer {

    public EventAnalyzer(ProjectModel model) {
        super(model);
    }

    public List<JavaClassInfo> analyze() {
        return byType("event");
    }

}
