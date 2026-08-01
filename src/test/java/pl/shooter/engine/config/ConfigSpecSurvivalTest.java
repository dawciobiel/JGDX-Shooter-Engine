package pl.shooter.engine.config;

import com.badlogic.gdx.files.FileHandle;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.ConfigSpec;
import com.electronwill.nightconfig.toml.TomlParser;
import org.junit.jupiter.api.Test;

import java.io.Reader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Checks that <b>every</b> key in every TOML config survives {@code ConfigSpec.correct()}.
 * <p>
 * NightConfig's {@code correct()} <em>deletes</em> entries the spec does not declare, and
 * {@code ConfigService} calls it on each {@code .toml} before Jackson maps the result. A key missing
 * from the spec therefore reads as absent, the model keeps its compiled default, and nothing reports
 * it — the file looks like it works and does not.
 * <p>
 * This began as a hand-kept list of a few keys, because full parity could not be switched on: the
 * specs were missing 35 keys between them and one of the gaps was believed to be load-bearing. That
 * belief turned out to be false (docs/tasks.md), the specs are complete as of 2026-08-01, and the
 * assertion is now the real one — a new key in a TOML fails the build until the spec declares it.
 */
class ConfigSpecSurvivalTest {

    /** Each TOML config and the spec that {@code ConfigService} applies to it. */
    private static final Map<String, Supplier<ConfigSpec>> SPECS = Map.of(
            "engine.toml", ConfigValidator::getEngineSpec,
            "rendering.toml", ConfigValidator::getRenderingSpec,
            "physics.toml", ConfigValidator::getPhysicsSpec,
            "audio.toml", ConfigValidator::getAudioSpec,
            "input.toml", ConfigValidator::getInputSpec);

    @Test
    void everyKeyInEveryTomlSurvivesCorrect() throws IOException {
        List<String> deleted = new ArrayList<>();

        for (Map.Entry<String, Supplier<ConfigSpec>> entry : new TreeMap<>(SPECS).entrySet()) {
            Path file = repoRoot().resolve("assets/data/configs/" + entry.getKey());
            List<String> before = flatten(parse(file));
            Config corrected = parse(file);
            entry.getValue().get().correct(corrected);

            Config original = parse(file);
            for (String key : before) {
                // Both assigned to Object first: Config.get is generic, so passing the call straight
                // into String.valueOf makes javac infer char[] and throw ClassCastException at runtime.
                Object was = original.get(key);
                Object after = corrected.get(key);
                if (after == null) {
                    deleted.add(entry.getKey() + " -> " + key + " (deleted)");
                } else if (!String.valueOf(was).equals(String.valueOf(after))) {
                    // correct() also substitutes the spec's default when the declared type does not
                    // match, which is a quieter failure than deletion: the key is there, the value is
                    // not the one in the file. A Double declared for an int field does this.
                    deleted.add(entry.getKey() + " -> " + key + " (value replaced: "
                            + was + " became " + after + ")");
                }
            }
        }

        assertEquals(List.of(), deleted,
                "correct() deleted these keys, so their value never reaches the model and the compiled "
                + "default wins silently; declare each in the matching ConfigValidator spec");
    }

    @Test
    void logPlayerStatsFromTheFileReachesTheModel() throws IOException {
        // One end-to-end case through the real loader, kept because this is the behaviour that was
        // broken first and the one that proves the chain, not just the spec.
        Path engineToml = repoRoot().resolve("assets/data/configs/engine.toml");
        Config raw = parse(engineToml);
        Object inFile = raw.get("data.debug.logPlayerStats");
        assertTrue(inFile instanceof Boolean,
                "engine.toml no longer carries data.debug.logPlayerStats as a boolean");

        // ConfigService reads through Gdx.files, which is null in a unit test unless something sets it.
        // Point it at the real file and put it back afterwards, the way AudioConfigTest does. The first
        // version of this test skipped that and passed locally only because another test had left a
        // mock behind — CI runs tests in a different order and caught it.
        com.badlogic.gdx.Files original = com.badlogic.gdx.Gdx.files;
        try {
            com.badlogic.gdx.Files files = mock(com.badlogic.gdx.Files.class);
            when(files.internal(anyString())).thenReturn(new FileHandle(engineToml.toFile()));
            com.badlogic.gdx.Gdx.files = files;

            boolean loaded = new ConfigService().getEngineConfig().debug.logPlayerStats;

            assertEquals(inFile, loaded, "the value in engine.toml did not survive into EngineConfig");
        } finally {
            com.badlogic.gdx.Gdx.files = original;
        }
    }

    /** Every leaf key in dotted form, which is what {@code ConfigSpec} declares and looks up. */
    private static List<String> flatten(Config config) {
        List<String> keys = new ArrayList<>();
        collect(config, "", keys);
        return keys;
    }

    private static void collect(Config config, String prefix, List<String> out) {
        config.valueMap().forEach((key, value) -> {
            if (value instanceof Config nested) {
                collect(nested, prefix + key + ".", out);
            } else {
                out.add(prefix + key);
            }
        });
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
