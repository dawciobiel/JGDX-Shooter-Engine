package pl.shooter.tools.inspector.app;

import java.nio.file.Path;

public record InspectorConfig(
        Path projectRoot,
        Path sourcePath,
        Path configPath,
        Path schemaPath,
        Path metadataPath
) {

    public static InspectorConfig defaults(Path projectRoot) {

        return new InspectorConfig(
                projectRoot,
                projectRoot.resolve("src/main/java"),
                projectRoot.resolve("assets/data/configs"),
                projectRoot.resolve("docs/schemas"),
                projectRoot.resolve("docs/metadata")
        );
    }
}
