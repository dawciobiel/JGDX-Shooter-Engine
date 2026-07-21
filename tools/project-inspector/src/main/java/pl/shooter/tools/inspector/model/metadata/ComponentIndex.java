package pl.shooter.tools.inspector.model.metadata;

import pl.shooter.tools.inspector.model.JavaClassInfo;

import java.util.List;

public final class ComponentIndex {

    private final List<JavaClassInfo> components;

    public ComponentIndex(List<JavaClassInfo> components) {
        this.components = components;
    }

    public List<JavaClassInfo> getComponents() {
        return components;
    }
}
