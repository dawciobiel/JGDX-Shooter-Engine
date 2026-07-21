package pl.shooter.tools.inspector.model;

import java.util.List;

public record ProjectInfo(
    String name,
    String rootPackage,
    List<String> sourceDirectories,
    List<String> resourceDirectories,
    List<String> assetDirectories,
    List<String> buildFiles
) {
}
