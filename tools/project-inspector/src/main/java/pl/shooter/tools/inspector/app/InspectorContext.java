package pl.shooter.tools.inspector.app;

import pl.shooter.tools.inspector.model.ProjectModel;

import java.nio.file.Path;

public record InspectorContext(
        InspectorConfig config,
        ProjectModel model
) {

    public Path projectRoot() {
        return config.projectRoot();
    }

    public Path sourcePath() {
        return config.sourcePath();
    }

    public Path configPath() {
        return config.configPath();
    }

    public Path schemaPath() {
        return config.schemaPath();
    }

    public Path metadataPath() {
        return config.metadataPath();
    }

}
