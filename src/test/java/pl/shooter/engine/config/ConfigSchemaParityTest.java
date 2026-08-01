package pl.shooter.engine.config;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlParser;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ties every file in {@code assets/data/configs/} to a JSON schema and to the model class that reads it.
 * <p>
 * CLAUDE.md makes model ⟷ schema ⟷ docs parity a hard rule and calls the schemas contracts, but nothing
 * verified it, and the result was what you would expect: six of the nine config files had no schema at
 * all, and {@code engine_config.schema.json} was missing ten fields including the whole
 * {@code entityRoles} section. {@code audio.toml} is the clearest case — it was added earlier in this
 * same session, moving the sound weights out of Java, and simply never got a schema.
 * <p>
 * {@link #everyConfigFileIsCoveredByASchema()} is the assertion that would have caught that: a new
 * config file fails the build until it appears in {@link #CONFIGS} with a schema behind it.
 * <p>
 * <b>What this does not check.</b> For TOML files there is a third contract — the NightConfig
 * {@code ConfigSpec} in {@code ConfigValidator}, whose {@code correct()} <em>deletes</em> keys the spec
 * does not declare. Those specs are badly incomplete and two of the gaps are live bugs, recorded in
 * docs/tasks.md with evidence; that is a behaviour fix rather than a documentation one, so it is not
 * bundled here. {@code AudioConfigTest} already covers the spec side for {@code audio.toml}, which is
 * the only one of the five that is complete.
 */
class ConfigSchemaParityTest {

    private static final ObjectMapper MAPPER = JsonService.getMapper();

    /** config file, schema file, model class, and the wrapper key the model sits under ({@code null} = whole document). */
    private record ConfigPair(String file, String schema, Class<?> model, String wrapper) {}

    private static final List<ConfigPair> CONFIGS = List.of(
            new ConfigPair("engine.toml", "engine_config",
                    pl.shooter.engine.config.models.EngineConfig.class, "data"),
            new ConfigPair("rendering.toml", "rendering",
                    pl.shooter.engine.config.models.RenderingConfig.class, null),
            new ConfigPair("physics.toml", "physics",
                    pl.shooter.engine.config.models.PhysicsConfig.class, "data"),
            new ConfigPair("audio.toml", "audio",
                    pl.shooter.engine.config.models.AudioConfig.class, "data"),
            // input.toml holds user overrides, input.json the shipped defaults; one model, one schema.
            new ConfigPair("input.toml", "input",
                    pl.shooter.engine.config.models.InputConfig.class, "data"),
            new ConfigPair("input.json", "input",
                    pl.shooter.engine.config.models.InputConfig.class, "data"),
            new ConfigPair("session.toml", "session",
                    pl.shooter.engine.config.models.PlayerConfig.class, null),
            new ConfigPair("game.json", "gameplay_config",
                    pl.shooter.engine.config.models.GameplayConfig.class, "data"),
            new ConfigPair("hud-layout.json", "hud-layout",
                    pl.shooter.engine.config.models.hud.HUDLayoutConfig.class, null));

    private static Path repoRoot;

    @BeforeAll
    static void locateRepoRoot() {
        Path candidate = Paths.get("").toAbsolutePath();
        while (candidate != null
                && !(Files.isDirectory(candidate.resolve("assets"))
                     && Files.exists(candidate.resolve("settings.gradle.kts")))) {
            candidate = candidate.getParent();
        }
        repoRoot = candidate;
        assertTrue(repoRoot != null, "could not locate the repository root");
    }

    @Test
    void everyConfigFileIsCoveredByASchema() throws IOException {
        Set<String> covered = new LinkedHashSet<>();
        for (ConfigPair pair : CONFIGS) covered.add(pair.file());

        List<String> uncovered = new ArrayList<>();
        try (Stream<Path> files = Files.list(repoRoot.resolve("assets/data/configs"))) {
            files.sorted().forEach(file -> {
                String name = file.getFileName().toString();
                if (name.endsWith(".md")) return;                    // prose next to the configs
                if (!covered.contains(name)) uncovered.add(name);
            });
        }

        assertEquals(List.of(), uncovered,
                "these config files have no schema behind them; add one under docs/schemas/ and list it "
                + "in CONFIGS, as CLAUDE.md requires for any config change");
    }

    @Test
    void everySchemaDescribesExactlyItsModel() throws Exception {
        List<String> problems = new ArrayList<>();

        for (ConfigPair pair : CONFIGS) {
            JsonNode schema = readSchema(pair.schema());
            JsonNode node = pair.wrapper() == null ? schema : schema.path("properties").path(pair.wrapper());
            compare(node, modelTree(pair.model()), pair.schema() + (pair.wrapper() == null ? "" : "." + pair.wrapper()),
                    problems, pair.wrapper() == null);
        }

        assertEquals(List.of(), problems,
                "a schema that does not match its model class is not a contract, it is a suggestion");
    }

    @Test
    void everyKeyInEveryConfigFileIsDescribed() throws Exception {
        List<String> undescribed = new ArrayList<>();

        for (ConfigPair pair : CONFIGS) {
            JsonNode schema = readSchema(pair.schema());
            Map<String, Object> contents = readConfig(repoRoot.resolve("assets/data/configs/" + pair.file()));
            collectUndescribed(contents, schema, pair.file(), undescribed);
        }

        assertEquals(List.of(), undescribed,
                "a key present in a config file and absent from its schema is exactly the drift this "
                + "test exists to stop");
    }

    // --- comparison ------------------------------------------------------------------------------

    /** Recursively compares a schema node against a model tree, in both directions. */
    private static void compare(JsonNode schema, Map<String, Object> model, String path,
            List<String> problems, boolean topLevel) {
        JsonNode described = schema.path("properties");
        Set<String> inSchema = new LinkedHashSet<>();
        described.fieldNames().forEachRemaining(inSchema::add);

        for (Map.Entry<String, Object> entry : model.entrySet()) {
            String field = entry.getKey();
            if (!inSchema.contains(field)) {
                problems.add(path + "." + field + " is on the model and not in the schema");
                continue;
            }
            if (entry.getValue() instanceof Map<?, ?> nested) {
                @SuppressWarnings("unchecked")
                Map<String, Object> cast = (Map<String, Object>) nested;
                compare(described.get(field), cast, path + "." + field, problems, false);
            }
        }
        for (String field : inSchema) {
            // 'version' is in every file and on only some models; it is documentation either way.
            if (topLevel && field.equals("version")) continue;
            if (!model.containsKey(field)) {
                problems.add(path + "." + field + " is in the schema and not on the model");
            }
        }
    }

    private static void collectUndescribed(Map<String, Object> config, JsonNode schema, String path,
            List<String> undescribed) {
        JsonNode described = schema.path("properties");
        JsonNode wildcard = schema.path("additionalProperties");
        for (Map.Entry<String, Object> entry : config.entrySet()) {
            String key = entry.getKey();
            if (described.has(key)) {
                if (entry.getValue() instanceof Map<?, ?> nested) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> cast = (Map<String, Object>) nested;
                    collectUndescribed(cast, described.get(key), path + "." + key, undescribed);
                }
            } else if (!wildcard.isObject() && !wildcard.asBoolean(false)) {
                undescribed.add(path + "." + key);
            }
        }
    }

    // --- reading ---------------------------------------------------------------------------------

    private static JsonNode readSchema(String name) throws IOException {
        return MAPPER.readTree(Files.readString(repoRoot.resolve("docs/schemas/" + name + ".schema.json")));
    }

    /** A config file as nested maps, whichever of the two formats it is written in. */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> readConfig(Path file) throws IOException {
        if (file.getFileName().toString().endsWith(".json")) {
            return MAPPER.readValue(Files.readString(file), Map.class);
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            return unwrap(new TomlParser().parse(reader));
        }
    }

    private static Map<String, Object> unwrap(Config config) {
        Map<String, Object> out = new LinkedHashMap<>();
        config.valueMap().forEach((key, value) ->
                out.put(key, value instanceof Config nested ? unwrap(nested) : value));
        return out;
    }

    /**
     * The model's mapped shape as nested maps: leaves are the field type's name, branches are nested
     * config classes.
     * <p>
     * Mirrors what Jackson reads, which is not simply "public fields": {@code RenderingConfig.screen} is
     * private with {@code @JsonProperty}, so annotated non-public fields count, and {@code @JsonProperty}
     * renames are honoured. {@code @JsonIgnore}, {@code static} and {@code transient} are skipped.
     */
    private static Map<String, Object> modelTree(Class<?> type) {
        return modelTree(type, 0);
    }

    private static Map<String, Object> modelTree(Class<?> type, int depth) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (depth > 6) return out;
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                int m = f.getModifiers();
                if (Modifier.isStatic(m) || Modifier.isTransient(m)) continue;
                if (!Modifier.isPublic(m) && !f.isAnnotationPresent(JsonProperty.class)) continue;
                if (f.isAnnotationPresent(JsonIgnore.class)) continue;

                JsonProperty annotation = f.getAnnotation(JsonProperty.class);
                String name = annotation != null && !annotation.value().isEmpty()
                        ? annotation.value() : f.getName();
                Class<?> t = f.getType();
                boolean nested = t.getName().startsWith("pl.shooter") && !t.isEnum()
                        && !Map.class.isAssignableFrom(t) && !List.class.isAssignableFrom(t);
                out.putIfAbsent(name, nested ? modelTree(t, depth + 1) : t.getSimpleName());
            }
        }
        return out;
    }
}
