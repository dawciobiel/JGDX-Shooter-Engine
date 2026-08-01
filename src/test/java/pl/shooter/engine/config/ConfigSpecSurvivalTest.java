package pl.shooter.engine.config;

import com.badlogic.gdx.files.FileHandle;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlParser;
import org.junit.jupiter.api.Test;

import java.io.Reader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Checks that specific keys in a TOML config survive {@code ConfigSpec.correct()}.
 * <p>
 * NightConfig's {@code correct()} <em>deletes</em> every entry the spec does not declare, and
 * {@code ConfigService} calls it on each {@code .toml} before Jackson maps the result. A key missing
 * from the spec therefore reads as absent, the model keeps its compiled default, and nothing reports
 * it — the file looks like it works and does not. That is how {@code showPlayerStats = true} sat in
 * {@code engine.toml} doing nothing.
 * <p>
 * <b>Why a list rather than full parity.</b> Asserting that every key in every TOML survives is the
 * right end state but cannot be turned on yet: {@code data.entityRoles} maps roles onto directories
 * such as {@code assets/entities/enemies/} which do not exist — prefabs live in
 * {@code assets/entities/prefabs/} — so making that table survive would stop every prefab from
 * loading. The deletion is accidentally load-bearing. Until that is decided (docs/tasks.md), keys get
 * added here as each is confirmed safe, and this test states plainly which ones are covered.
 * <p>
 * The assertion is on the key still being <em>present</em>, not on its value, so it holds whichever way
 * the flag is currently set in the file.
 */
class ConfigSpecSurvivalTest {

    /** Keys confirmed safe to honour, with the file they live in. */
    private static final List<String> ENGINE_KEYS_THAT_MUST_SURVIVE = List.of(
            "data.debug.showPlayerStats",
            // The ones that already worked; here so a future spec edit cannot quietly drop them.
            "data.debug.showHitboxes",
            "data.debug.showFps",
            "data.debug.startMap",
            "data.rendererMode",
            "data.performance.targetFps");

    @Test
    void theEngineSpecKeepsTheKeysWeDependOn() throws IOException {
        Config config = parse(repoRoot().resolve("assets/data/configs/engine.toml"));
        ConfigValidator.getEngineSpec().correct(config);

        List<String> deleted = new ArrayList<>();
        for (String key : ENGINE_KEYS_THAT_MUST_SURVIVE) {
            Object value = config.get(key);
            if (value == null) deleted.add(key);
        }

        assertEquals(List.of(), deleted,
                "correct() deleted these keys, so their value in engine.toml never reaches the model "
                + "and the compiled default wins silently; add each to ConfigValidator.getEngineSpec()");
    }

    @Test
    void showPlayerStatsFromTheFileReachesTheModel() throws IOException {
        // End to end through the real loader rather than the spec alone: this is the behaviour that was
        // broken. Compares against whatever the file says, so flipping the flag does not break the test.
        Path engineToml = repoRoot().resolve("assets/data/configs/engine.toml");
        Config raw = parse(engineToml);
        Object inFile = raw.get("data.debug.showPlayerStats");
        assertTrue(inFile instanceof Boolean,
                "engine.toml no longer carries data.debug.showPlayerStats as a boolean");

        // ConfigService reads through Gdx.files, which is null in a unit test unless something sets it.
        // Point it at the real file and put it back afterwards, the way AudioConfigTest does. The first
        // version of this test skipped that and passed locally only because another test had left a
        // mock behind — CI runs tests in a different order and caught it.
        com.badlogic.gdx.Files original = com.badlogic.gdx.Gdx.files;
        try {
            com.badlogic.gdx.Files files = mock(com.badlogic.gdx.Files.class);
            when(files.internal(anyString())).thenReturn(new FileHandle(engineToml.toFile()));
            com.badlogic.gdx.Gdx.files = files;

            boolean loaded = new ConfigService().getEngineConfig().debug.showPlayerStats;

            assertEquals(inFile, loaded,
                    "the value in engine.toml did not survive into EngineConfig");
        } finally {
            com.badlogic.gdx.Gdx.files = original;
        }
    }

    private static Config parse(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file)) {
            return new TomlParser().parse(reader);
        }
    }

    private static Path repoRoot() {
        Path candidate = Paths.get("").toAbsolutePath();
        while (candidate != null
                && !(Files.isDirectory(candidate.resolve("assets"))
                     && Files.exists(candidate.resolve("settings.gradle.kts")))) {
            candidate = candidate.getParent();
        }
        assertTrue(candidate != null, "could not locate the repository root");
        return candidate;
    }
}
