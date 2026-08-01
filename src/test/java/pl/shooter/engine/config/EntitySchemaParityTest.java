package pl.shooter.engine.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.ecs.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Holds {@code docs/schemas/entity.schema.json} to the component registry it is supposed to describe.
 * <p>
 * CLAUDE.md sends anyone building a prefab to the schemas and calls them contracts, and the schema is
 * what an IDE reads to offer completions. It had drifted badly: 15 of 41 registered aliases described,
 * and several of those 15 listed a fraction of their fields — {@code Weapon} had 6 of 33, {@code
 * Transform} had none of its three. A prefab author reading it would conclude those fields do not
 * exist.
 * <p>
 * Drift was invisible because nothing compared the two, and it cannot be caught by validation either:
 * the schema sets no {@code additionalProperties: false}, so an undescribed field validates fine. The
 * only signal was a missing IDE completion, which reads as "this field is not supported".
 * <p>
 * <b>What counts as a field here.</b> The components are plain public-field carriers and Jackson maps
 * them by field, so this reflects public instance fields. {@code @JsonIgnore}, {@code static} and
 * {@code transient} are skipped — the mapper does not read them, so the schema should not advertise
 * them. Nested configuration classes ({@code AnimationData}, {@code SoundDefinition}) are not
 * recursed into: the field that holds them is described as an object and their own contents are
 * covered where those types are documented.
 */
class EntitySchemaParityTest {

    private static final ObjectMapper MAPPER = JsonService.getMapper();

    private static Path repoRoot;
    private static JsonNode schemaComponents;
    private static Map<String, Class<? extends Component>> registry;

    @BeforeAll
    static void load() throws Exception {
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
        // The component block lives under definitions so entity_template.schema.json can $ref it;
        // properties.components is only a pointer at it.
        schemaComponents = schema.path("definitions").path("components").path("properties");
        assertTrue(schemaComponents.isObject(),
                "entity.schema.json has no definitions/components/properties block");

        registry = registeredComponents();
        assertTrue(registry.size() > 30, "expected the full component registry, got " + registry.size());
    }

    /**
     * The alias table straight from {@link PrefabService}, read through its private field.
     * <p>
     * Reflection rather than a new accessor: the registry is deliberately not part of the service's
     * API, and adding a getter only so a test can enumerate it would widen a public surface for the
     * benefit of one caller. Reading the map the loader actually consults is also the point — a
     * hand-kept copy of the alias list in this test would be one more thing that can drift.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Class<? extends Component>> registeredComponents() throws Exception {
        PrefabService service = new PrefabService(new ConfigService());
        Field field = PrefabService.class.getDeclaredField("componentRegistry");
        field.setAccessible(true);
        return new TreeMap<>((Map<String, Class<? extends Component>>) field.get(service));
    }

    /** Public instance fields Jackson will read from a config file, including inherited ones. */
    private static Set<String> mappedFields(Class<?> type) {
        Set<String> names = new LinkedHashSet<>();
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                int m = f.getModifiers();
                if (!Modifier.isPublic(m) || Modifier.isStatic(m) || Modifier.isTransient(m)) continue;
                if (f.isAnnotationPresent(JsonIgnore.class)) continue;
                names.add(f.getName());
            }
        }
        return names;
    }

    @Test
    void everyRegisteredAliasIsDescribed() {
        List<String> undescribed = new ArrayList<>();
        for (String alias : registry.keySet()) {
            if (!schemaComponents.has(alias)) {
                undescribed.add(alias + " (" + registry.get(alias).getSimpleName() + ")");
            }
        }

        assertEquals(List.of(), undescribed,
                "these component aliases are registered in PrefabService but absent from "
                + "docs/schemas/entity.schema.json, so a prefab author has no way to discover them");
    }

    @Test
    void everyDescribedComponentIsActuallyRegistered() {
        // The other direction: a schema entry for an alias the loader does not know would advertise a
        // component that silently does nothing, logged only as "Unknown component alias" at WARN.
        List<String> unknown = new ArrayList<>();
        schemaComponents.fieldNames().forEachRemaining(alias -> {
            if (!registry.containsKey(alias)) unknown.add(alias);
        });

        assertEquals(List.of(), unknown,
                "entity.schema.json describes aliases that PrefabService does not register");
    }

    @Test
    void everyDescribedComponentListsAllItsFields() {
        List<String> gaps = new ArrayList<>();
        for (Map.Entry<String, Class<? extends Component>> entry : registry.entrySet()) {
            String alias = entry.getKey();
            JsonNode described = schemaComponents.path(alias).path("properties");
            Set<String> declared = mappedFields(entry.getValue());

            for (String field : declared) {
                if (!described.has(field)) {
                    gaps.add(alias + "." + field);
                }
            }
        }

        assertEquals(List.of(), gaps,
                "these fields exist on the component and are read by the mapper, but the schema does "
                + "not mention them, so nothing offers them as a completion");
    }

    @Test
    void theSchemaDescribesNoFieldThatDoesNotExist() {
        // A stale name is worse than a missing one: it invites a prefab to set something that is
        // silently dropped, because the mapper ignores unknown properties.
        List<String> stale = new ArrayList<>();
        for (Map.Entry<String, Class<? extends Component>> entry : registry.entrySet()) {
            String alias = entry.getKey();
            Set<String> declared = mappedFields(entry.getValue());
            JsonNode described = schemaComponents.path(alias).path("properties");
            described.fieldNames().forEachRemaining(field -> {
                if (!declared.contains(field)) stale.add(alias + "." + field);
            });
        }

        assertEquals(List.of(), stale,
                "these names are in the schema but are not fields of the component class");
    }
}
