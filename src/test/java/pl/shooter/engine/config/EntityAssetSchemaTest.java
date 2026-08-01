package pl.shooter.engine.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks every prefab and template against the component contract in
 * {@code docs/schemas/entity.schema.json}.
 * <p>
 * This is the half that was missing. {@link EntitySchemaParityTest} ties the schema to the code, so
 * the schema is a true list of what exists; nothing tied the <em>assets</em> to it. The engine does not
 * either: the mapper is configured to ignore unknown properties, so {@code minIntervall} or a
 * misspelled alias costs nothing at load time and silently leaves a value at its default. That failure
 * mode has cost this project real time more than once, always presenting as a feature that quietly
 * does nothing.
 * <p>
 * The schema's own {@code additionalProperties: false} states the same rule declaratively, and an IDE
 * will honour it — but no build step validates JSON against a schema here, and adding a validator
 * dependency for two constraints this simple is not worth it. This test enforces exactly those two:
 * every component alias is one the schema describes, and every field inside a component block is one
 * the schema lists.
 * <p>
 * <b>Only the first level inside a component block is checked.</b> Below that, keys are data rather
 * than field names — animation state names under {@code Animation.config}, action names under
 * {@code Sound.actions}, fire-mode names under {@code Weapon.fireModes} — and the schema does not
 * pretend to enumerate them.
 * <p>
 * Templates are covered here too, and they are the ones that needed it most: they carry no top-level
 * {@code type}, so {@code entity.schema.json} rejects the whole file rather than checking it, and
 * deep-merge sends each of them into several entities at once, so a typo there costs more than the
 * same typo in one prefab. {@code entity_template.schema.json} now describes that shape and references
 * the shared {@code definitions/components} so the two cannot drift apart.
 */
class EntityAssetSchemaTest {

    private static final ObjectMapper MAPPER = JsonService.getMapper();

    private static Path repoRoot;
    private static JsonNode componentContract;

    @BeforeAll
    static void load() throws IOException {
        Path candidate = Paths.get("").toAbsolutePath();
        while (candidate != null
                && !(Files.isDirectory(candidate.resolve("assets"))
                     && Files.exists(candidate.resolve("settings.gradle.kts")))) {
            candidate = candidate.getParent();
        }
        repoRoot = candidate;
        assertTrue(repoRoot != null, "could not locate the repository root");

        JsonNode schema = MAPPER.readTree(
                Files.readString(repoRoot.resolve("docs/schemas/entity.schema.json")));
        componentContract = schema.path("definitions").path("components").path("properties");
        assertTrue(componentContract.isObject(),
                "entity.schema.json has no definitions/components/properties block; if the components "
                + "block moved, entity_template.schema.json's $ref moved with it and needs updating too");
    }

    @Test
    void everyComponentUsedInAnAssetIsOneTheSchemaDescribes() throws IOException {
        List<String> unknown = new ArrayList<>();

        for (Path file : entityFiles()) {
            JsonNode components = MAPPER.readTree(Files.readString(file)).path("components");
            if (!components.isObject()) continue;

            Iterator<String> aliases = components.fieldNames();
            while (aliases.hasNext()) {
                String alias = aliases.next();
                if (!componentContract.has(alias)) {
                    unknown.add(relative(file) + " uses '" + alias + "'");
                }
            }
        }

        assertEquals(List.of(), unknown,
                "PrefabEntityBuilder logs 'Unknown component alias' at WARN and carries on, so a "
                + "misspelled alias means the component is simply absent at runtime");
    }

    @Test
    void everyFieldSetInAnAssetIsOneTheSchemaLists() throws IOException {
        List<String> unknown = new ArrayList<>();

        for (Path file : entityFiles()) {
            JsonNode components = MAPPER.readTree(Files.readString(file)).path("components");
            if (!components.isObject()) continue;

            Iterator<String> aliases = components.fieldNames();
            while (aliases.hasNext()) {
                String alias = aliases.next();
                JsonNode described = componentContract.path(alias);
                if (!described.path("properties").isObject()) continue;  // unknown alias: other test

                collectUnknown(components.get(alias), described, relative(file) + " sets " + alias,
                        unknown);
            }
        }

        assertEquals(List.of(), unknown,
                "the mapper ignores unknown properties, so a misspelled field name leaves the real one "
                + "at its default and nothing says so");
    }

    /**
     * Walks a config block against its schema node, reporting keys the schema does not list.
     * <p>
     * How deep to go is decided by the schema itself: it descends into a nested object only when that
     * field is described with its own {@code properties}, which is exactly the signal that the keys
     * inside are field names. Where a field is described as a bare {@code {"type": "object"}} the keys
     * below it are data — animation state names under {@code Animation.config}, action names under
     * {@code Sound.actions}, fire-mode names under {@code Weapon.fireModes} — and are left alone.
     * <p>
     * Getting this wrong in the lenient direction is not hypothetical: checking only the first level
     * missed a misspelled {@code primaryColour} inside {@code Renderer.properties}, which is where most
     * of a prefab's visual configuration actually lives.
     */
    private static void collectUnknown(JsonNode body, JsonNode schemaNode, String path,
            List<String> unknown) {
        if (body == null || !body.isObject()) return;

        JsonNode described = schemaNode.path("properties");
        Set<String> allowed = new LinkedHashSet<>();
        described.fieldNames().forEachRemaining(allowed::add);

        Iterator<String> fields = body.fieldNames();
        while (fields.hasNext()) {
            String field = fields.next();
            if (!allowed.contains(field)) {
                unknown.add(path + "." + field);
                continue;
            }
            JsonNode fieldSchema = described.get(field);
            if (fieldSchema.path("properties").isObject()) {
                collectUnknown(body.get(field), fieldSchema, path + "." + field, unknown);
            }
        }
    }

    @Test
    void theTemplateSchemaStillPointsAtTheSharedComponentContract() throws IOException {
        // The whole reason entity_template.schema.json exists is to reuse one contract rather than keep
        // a second copy. If this $ref breaks, the templates silently stop being described.
        JsonNode template = MAPPER.readTree(
                Files.readString(repoRoot.resolve("docs/schemas/entity_template.schema.json")));

        String ref = template.path("properties").path("components").path("$ref").asText();
        assertEquals("entity.schema.json#/definitions/components", ref,
                "the template schema no longer references the shared component definition");
    }

    /**
     * Every per-role prefab schema must defer to the shared contract rather than list components itself.
     * <p>
     * These four are the reason this assertion exists. Each kept its own partial copy of the component
     * list and every one of them had drifted: {@code weapon} described 26 of 33 fields, {@code
     * projectile} 13 of 17, {@code character} listed {@code Sound.soundPaths} — the pre-rewrite sound
     * format {@code SoundComponent} dropped without backward compatibility — and {@code ammo} described
     * an {@code Ammo} component with five fields that exist on no registered component and in no asset.
     * A prefab author following either of the last two would have written a block the engine discards
     * without a word.
     */
    @Test
    void everyPerRoleSchemaDefersToTheSharedComponentContract() throws IOException {
        List<String> problems = new ArrayList<>();

        for (String name : List.of("ammo", "character", "projectile", "weapon")) {
            JsonNode schema = MAPPER.readTree(
                    Files.readString(repoRoot.resolve("docs/schemas/" + name + ".schema.json")));
            JsonNode components = schema.path("properties").path("components");

            if (!components.has("$ref")) {
                problems.add(name + ".schema.json describes components itself instead of $ref-ing "
                        + "entity.schema.json#/definitions/components");
            } else if (!"entity.schema.json#/definitions/components".equals(components.get("$ref").asText())) {
                problems.add(name + ".schema.json points its $ref somewhere else: "
                        + components.get("$ref").asText());
            }
        }

        assertEquals(List.of(), problems, "a second copy of the component list is how these drifted before");
    }

    @Test
    void theSchemaDescribesTheCompositionMechanismThePrefabsActuallyUse() throws IOException {
        // 54 of the 55 prefabs are composed with "templates" and none use "parent", yet the schema
        // described only "parent" — so the one key every prefab depends on was undocumented, and
        // tightening additionalProperties at the file level would have rejected all of them.
        JsonNode schema = MAPPER.readTree(
                Files.readString(repoRoot.resolve("docs/schemas/entity.schema.json")));
        JsonNode properties = schema.path("properties");

        assertTrue(properties.has("templates"), "entity.schema.json does not describe 'templates'");
        assertEquals("array", properties.path("templates").path("type").asText());
        assertTrue(properties.has("parent"), "entity.schema.json stopped describing 'parent', "
                + "which PrefabService still reads");
    }

    @Test
    void noPrefabCarriesATopLevelKeyTheSchemaDoesNotDescribe() throws IOException {
        // entity.schema.json now sets additionalProperties: false at the file level, so this is the
        // asset-side half of that claim: it only holds because every prefab sticks to the five keys
        // EntityPrefab declares.
        Set<String> allowed = new LinkedHashSet<>();
        MAPPER.readTree(Files.readString(repoRoot.resolve("docs/schemas/entity.schema.json")))
                .path("properties").fieldNames().forEachRemaining(allowed::add);

        List<String> unexpected = new ArrayList<>();
        for (Path file : prefabFiles()) {
            JsonNode root = MAPPER.readTree(Files.readString(file));
            root.fieldNames().forEachRemaining(key -> {
                if (!allowed.contains(key)) unexpected.add(relative(file) + " has '" + key + "'");
            });
        }

        assertEquals(List.of(), unexpected, "top-level prefab keys must be ones the schema describes");
    }

    @Test
    void everyTemplateMatchesTheShapeTheTemplateSchemaDeclares() throws IOException {
        // Deliberately narrow: components is required, and nothing beyond version/type/components is
        // allowed. Enough to catch a template that is silently a no-op because its blocks sit at the
        // wrong level.
        Set<String> allowedTopLevel = Set.of("version", "type", "components");
        List<String> problems = new ArrayList<>();

        for (Path file : templateFiles()) {
            JsonNode root = MAPPER.readTree(Files.readString(file));
            if (!root.path("components").isObject()) {
                problems.add(relative(file) + " has no components block");
            }
            root.fieldNames().forEachRemaining(key -> {
                if (!allowedTopLevel.contains(key)) {
                    problems.add(relative(file) + " has unexpected top-level key '" + key + "'");
                }
            });
        }

        assertEquals(List.of(), problems, "template files must be {version?, type?, components}");
    }

    private static String relative(Path file) {
        return repoRoot.relativize(file).toString();
    }

    /** Prefab configs and template fragments — everything carrying a components block. */
    private static List<Path> entityFiles() throws IOException {
        List<Path> files = new ArrayList<>(prefabFiles());
        files.addAll(templateFiles());
        return files;
    }

    private static List<Path> prefabFiles() throws IOException {
        try (Stream<Path> walk = Files.walk(repoRoot.resolve("assets/entities/prefabs"))) {
            return walk.filter(p -> p.getFileName().toString().equals("config.json")).sorted().toList();
        }
    }

    private static List<Path> templateFiles() throws IOException {
        try (Stream<Path> walk = Files.walk(repoRoot.resolve("assets/entities/templates"))) {
            return walk.filter(p -> p.getFileName().toString().endsWith(".json")).sorted().toList();
        }
    }
}
