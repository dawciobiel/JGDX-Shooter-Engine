package pl.shooter.tools.inspector.scanner;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfigurationScannerTest {

    @Test
    void returnsSortedRelativePathsAndSkipsNonConfigFiles(@TempDir Path projectRoot) throws IOException {

        Path configRoot = projectRoot.resolve("assets/data/configs");
        Files.createDirectories(configRoot);
        Files.writeString(configRoot.resolve("game.json"), "{}");
        Files.writeString(configRoot.resolve("engine.toml"), "");
        Files.writeString(configRoot.resolve("_README.md"), "ignored");

        List<String> configs = ConfigurationScanner.scan(projectRoot);

        assertEquals(
                List.of(
                        "assets/data/configs/engine.toml",
                        "assets/data/configs/game.json"
                ),
                configs
        );
    }

    @Test
    void returnsEmptyWhenConfigDirMissing(@TempDir Path projectRoot) {

        assertEquals(List.of(), ConfigurationScanner.scan(projectRoot));
    }
}
