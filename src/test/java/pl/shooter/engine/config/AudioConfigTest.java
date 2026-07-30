package pl.shooter.engine.config;

import com.badlogic.gdx.files.FileHandle;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.file.FileConfig;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pl.shooter.engine.config.models.AudioConfig;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Guards the audio mix now that it lives in data/configs/audio.toml instead of as literals in
 * {@code SoundSystem}.
 * <p>
 * Moving a value from Java into configuration adds two ways for it to stop working, both silent. A key
 * whose name does not match a field is dropped by Jackson, which is configured not to fail on unknown
 * properties. A key that {@code ConfigValidator.getAudioSpec()} does not declare is deleted outright by
 * NightConfig's {@code correct()} before Jackson ever sees it. Either way the sound keeps playing at
 * the compiled default and the config file reads as though it were in charge. That failure mode has
 * cost this subsystem more time than every real bug in it put together, so all three sides are checked
 * here rather than trusted.
 */
class AudioConfigTest {

    /**
     * The mix as it was compiled into {@code SoundSystem} before this file existed.
     * <p>
     * Frozen deliberately: moving these numbers out of Java was supposed to change nothing audible, and
     * this is the only thing that can say so. When a weight is genuinely retuned by ear, the new value
     * goes here in the same commit — the table is a record of intent, not a lock.
     */
    private static final Map<String, Float> WEIGHTS_BEFORE_THE_MOVE = new LinkedHashMap<>();

    static {
        WEIGHTS_BEFORE_THE_MOVE.put("death", 0.8f);
        WEIGHTS_BEFORE_THE_MOVE.put("taunt", 0.8f);
        WEIGHTS_BEFORE_THE_MOVE.put("explosion", 0.8f);
        WEIGHTS_BEFORE_THE_MOVE.put("melee", 0.7f);
        WEIGHTS_BEFORE_THE_MOVE.put("hit", 0.6f);
        WEIGHTS_BEFORE_THE_MOVE.put("idle", 0.6f);
        WEIGHTS_BEFORE_THE_MOVE.put("pickup", 0.5f);
        WEIGHTS_BEFORE_THE_MOVE.put("reload", 0.5f);
        WEIGHTS_BEFORE_THE_MOVE.put("shoot", 0.4f);
        WEIGHTS_BEFORE_THE_MOVE.put("walk", 0.4f);
        WEIGHTS_BEFORE_THE_MOVE.put("sustained", 0.4f);
        WEIGHTS_BEFORE_THE_MOVE.put("shootDefault", 0.3f);
        WEIGHTS_BEFORE_THE_MOVE.put("empty", 0.3f);
        WEIGHTS_BEFORE_THE_MOVE.put("weaponIdle", 0.2f);
    }

    private static Path audioToml;

    @BeforeAll
    static void locateConfig() {
        Path candidate = Paths.get("").toAbsolutePath();
        while (candidate != null && !Files.isRegularFile(candidate.resolve("assets/data/configs/audio.toml"))) {
            candidate = candidate.getParent();
        }
        assertTrue(candidate != null, "could not locate assets/data/configs/audio.toml from " + Paths.get("").toAbsolutePath());
        audioToml = candidate.resolve("assets/data/configs/audio.toml");
    }

    /** The {@code [data.weights]} table as the file actually declares it. */
    private static Config weightsFromFile() {
        try (FileConfig config = FileConfig.of(audioToml)) {
            config.load();
            Config weights = config.get("data.weights");
            assertTrue(weights != null, "audio.toml declares no [data.weights] table");
            return Config.copy(weights);
        }
    }

    /** The same table after {@code correct()} — that is, as much of it as the engine will really see. */
    private static Config weightsAfterValidation() {
        try (FileConfig config = FileConfig.of(audioToml)) {
            config.load();
            ConfigValidator.getAudioSpec().correct(config);
            Config weights = config.get("data.weights");
            assertTrue(weights != null, "validation removed the whole [data.weights] table");
            return Config.copy(weights);
        }
    }

    /** Weight names the file declares, read through {@code entrySet} because {@code valueMap} is deprecated. */
    private static TreeSet<String> keysOf(Config config) {
        TreeSet<String> keys = new TreeSet<>();
        for (Config.Entry entry : config.entrySet()) keys.add(entry.getKey());
        return keys;
    }

    private static TreeSet<String> modelFieldNames() {
        TreeSet<String> names = new TreeSet<>();
        for (Field field : AudioConfig.WeightsConfig.class.getDeclaredFields()) {
            if (!field.isSynthetic()) names.add(field.getName());
        }
        return names;
    }

    @Test
    void everyKeyInTheFileHasAFieldToLandOn() {
        // Jackson ignores unknown properties here, so a mistyped key would be read, discarded, and leave
        // the sound playing at its compiled default — with the file suggesting otherwise.
        TreeSet<String> fields = modelFieldNames();
        for (String key : keysOf(weightsFromFile())) {
            assertTrue(fields.contains(key),
                    "audio.toml declares weight '" + key + "' but AudioConfig.WeightsConfig has no such field");
        }
    }

    @Test
    void everyFieldOnTheModelIsDeclaredInTheFile() {
        // The other direction: a weight added in Java and forgotten in the TOML is not broken, but it is
        // invisible to whoever is tuning the mix, which defeats the point of moving it out of Java.
        TreeSet<String> declared = keysOf(weightsFromFile());
        for (String field : modelFieldNames()) {
            assertTrue(declared.contains(field),
                    "AudioConfig.WeightsConfig has weight '" + field + "' that audio.toml never declares");
        }
    }

    @Test
    void validationKeepsEveryWeight() {
        // The trap that is invisible by inspection: ConfigSpec.correct() deletes what the spec does not
        // declare. A weight missing from getAudioSpec() would vanish between loading and mapping.
        TreeSet<String> beforeValidation = keysOf(weightsFromFile());
        TreeSet<String> afterValidation = keysOf(weightsAfterValidation());

        beforeValidation.removeAll(afterValidation);
        assertTrue(beforeValidation.isEmpty(),
                "validation dropped weights missing from ConfigValidator.getAudioSpec(): " + beforeValidation);
    }

    @Test
    void validationLeavesTheValuesAlone() {
        // correct() does not only delete — it also substitutes its own default for an entry it considers
        // malformed. An int where a float is expected is the easy way to trip this, and it would silently
        // reset the weight rather than fail.
        Config validated = weightsAfterValidation();
        for (Config.Entry entry : weightsFromFile().entrySet()) {
            Object survived = validated.get(entry.getKey());
            assertEquals(entry.getValue(), survived,
                    "validation changed weight '" + entry.getKey() + "'; is it declared with the right type?");
        }
    }

    @Test
    void theFileAgreesWithTheModelDefaults() {
        // The defaults are what applies when audio.toml cannot be read at all, so a file that disagrees
        // with them means the mix depends on whether loading succeeded — the kind of difference nobody
        // notices until a build is packaged without the file.
        AudioConfig.WeightsConfig defaults = new AudioConfig().weights;
        Config file = weightsFromFile();

        for (String name : modelFieldNames()) {
            Object declared = file.get(name);
            assertTrue(declared instanceof Number, "weight '" + name + "' is not a number in audio.toml");
            assertEquals(((Number) declared).floatValue(), floatField(defaults, name), 1e-6f,
                    "audio.toml and the AudioConfig default disagree on weight '" + name + "'");
        }
    }

    @Test
    void theMixStillSoundsAsItDidWhenItLivedInJava() {
        AudioConfig.WeightsConfig defaults = new AudioConfig().weights;

        assertEquals(WEIGHTS_BEFORE_THE_MOVE.keySet(), modelFieldNames(),
                "the set of weights changed; if that is intended, update WEIGHTS_BEFORE_THE_MOVE too");

        for (Map.Entry<String, Float> entry : WEIGHTS_BEFORE_THE_MOVE.entrySet()) {
            assertEquals(entry.getValue(), floatField(defaults, entry.getKey()), 1e-6f,
                    "weight '" + entry.getKey() + "' no longer matches what SoundSystem used to compile in");
        }
    }

    @Test
    void theServiceReallyDeliversWhatTheFileSays(@TempDir Path tempDir) throws Exception {
        // Everything above compares the file, the model and the spec against each other, and none of it
        // proves the loader between them delivers anything at all. An unhandled [data] wrapper, a parser
        // that never runs, an exception swallowed into `new AudioConfig()` — each would leave every other
        // test green while the file did nothing.
        //
        // Which is why this test cannot use the real audio.toml: its values are deliberately identical to
        // the model defaults, so a service ignoring the file entirely would return exactly the expected
        // numbers and pass. The weights therefore come from a file written here, with values that match
        // no default, fed to the real ConfigService by pointing Gdx.files at it. Now "the engine stopped
        // reading the file" is a failure rather than a coincidence.
        Path probe = tempDir.resolve("probe.toml");
        StringBuilder toml = new StringBuilder("version = \"1.0.0\"\n\n[data.weights]\n");
        Map<String, Float> expected = new LinkedHashMap<>();
        float value = 0.11f;
        for (String name : modelFieldNames()) {
            expected.put(name, value);
            toml.append(name).append(" = ").append(value).append('\n');
            value += 0.01f;  // every weight distinct, so a mix-up between two of them is visible
        }
        Files.writeString(probe, toml);

        com.badlogic.gdx.Files original = com.badlogic.gdx.Gdx.files;
        try {
            com.badlogic.gdx.Files files = mock(com.badlogic.gdx.Files.class);
            when(files.internal(anyString())).thenReturn(new FileHandle(probe.toFile()));
            com.badlogic.gdx.Gdx.files = files;

            AudioConfig.WeightsConfig loaded = new ConfigService().getAudioConfig().weights;

            for (Map.Entry<String, Float> entry : expected.entrySet()) {
                assertEquals(entry.getValue(), floatField(loaded, entry.getKey()), 1e-6f,
                        "ConfigService did not deliver weight '" + entry.getKey() + "' from the config file");
            }
        } finally {
            com.badlogic.gdx.Gdx.files = original;
        }
    }

    private static float floatField(AudioConfig.WeightsConfig weights, String name) {
        try {
            return AudioConfig.WeightsConfig.class.getDeclaredField(name).getFloat(weights);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("no weight field named '" + name + "'", e);
        }
    }
}
