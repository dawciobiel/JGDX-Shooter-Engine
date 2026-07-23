package pl.shooter.tools.inspector.util;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PathFormatTest {

    @Test
    void joinsElementsWithForwardSlashes() {
        assertEquals(
                "assets/data/configs/engine.toml",
                PathFormat.toSlashPath(Path.of("assets", "data", "configs", "engine.toml"))
        );
    }

    @Test
    void joinsElementsIntoPackageName() {
        assertEquals(
                "pl.shooter.engine.ecs",
                PathFormat.toPackageName(Path.of("pl", "shooter", "engine", "ecs"))
        );
    }
}
