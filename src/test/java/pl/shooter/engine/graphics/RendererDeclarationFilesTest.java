package pl.shooter.engine.graphics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.config.JsonService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the renderer declarations in every prefab, after templates are merged in.
 * <p>
 * <b>What this is and is not for.</b> It would be easy to read this test as "otherwise the objects
 * would be invisible". That is not true, and the task note that said so was wrong:
 * {@link ProceduralCharacterRenderer} substitutes a white circle of radius 16 for a missing
 * {@code primaryColor} and {@code radius}, so an entity declaring nothing still appears. Correctness
 * is handled by {@link CharacterRendererFactory} degrading instead of throwing, and that is covered by
 * {@code CharacterRendererFactoryTest}.
 * <p>
 * What this test actually protects is <em>telling the placeholders apart</em>. While the art is
 * unfinished — the stated state of this project — an entity whose atlas is missing falls back to a
 * shape, and if none of them declare colours they all fall back to the same white circle. Declaring
 * per-category colour and size is what makes a screen full of placeholders readable. That is a
 * legibility guarantee, not a crash guarantee, and it is worth a red build only because the work of
 * filling these in is easy to undo by accident: one new prefab that forgets them looks fine until the
 * day its atlas is missing.
 */
class RendererDeclarationFilesTest {

    private static final ObjectMapper MAPPER = JsonService.getMapper();

    /** Procedural parameters every renderer declaration is expected to carry. */
    private static final Set<String> REQUIRED_PROCEDURAL = Set.of("primaryColor", "radius");

    /**
     * Prefabs allowed to omit them, with the reason. Empty on purpose — every renderer in the
     * repository currently declares both, and an entry here should be a decision rather than a way to
     * make the build green.
     */
    private static final Map<String, String> ACCEPTED_GAPS = Map.of();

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
    void everyRendererDeclaresItsProceduralParameters() throws IOException {
        List<String> missing = new ArrayList<>();

        for (Path prefab : prefabConfigs()) {
            String name = prefab.getParent().getFileName().toString();
            JsonNode renderer = mergedComponent(prefab, "Renderer");
            if (renderer == null) continue;   // triggers, props on the ObjectRenderer path, and so on

            JsonNode properties = renderer.get("properties");
            for (String field : REQUIRED_PROCEDURAL) {
                boolean present = properties != null && properties.has(field);
                if (!present && !ACCEPTED_GAPS.containsKey(name)) {
                    missing.add(name + " is missing '" + field + "'");
                }
            }
        }

        assertEquals(List.of(), missing,
                "a renderer with no procedural parameters falls back to an anonymous white circle; "
                + "declare them in the prefab or in the visuals/base template it uses");
    }

    @Test
    void theRenderProbeKeepsACompleteDeclarationForBothModes() throws IOException {
        // PROP_render_probe exists to be switched between modes without changing anything else, which
        // only works while one config carries a full set for each. Its README documents the cases.
        JsonNode renderer = mergedComponent(
                repoRoot.resolve("assets/entities/prefabs/PROP_render_probe/config.json"), "Renderer");
        assertTrue(renderer != null, "PROP_render_probe has no Renderer component");

        JsonNode properties = renderer.get("properties");
        assertTrue(properties != null, "PROP_render_probe declares no renderer properties");
        for (String field : List.of("primaryColor", "accentColor", "radius", "isCircle",
                "atlasPath", "regionName", "width", "height")) {
            assertTrue(properties.has(field), "PROP_render_probe stopped declaring '" + field + "'");
        }
    }

    @Test
    void theProbeDoesNotAlsoTakeThePrimitiveRenderPath() throws IOException {
        // base/prop_default.json brings an ObjectRenderer with it. If the probe ever picks up that
        // template it will be drawn twice, once per path, and stop being a clean probe of this one.
        Path config = repoRoot.resolve("assets/entities/prefabs/PROP_render_probe/config.json");
        assertTrue(mergedComponent(config, "ObjectRenderer") == null,
                "PROP_render_probe gained an ObjectRenderer, so it now draws through two paths at once");
    }

    /**
     * Resolves one component the way {@code PrefabService} does: templates in declaration order, each
     * deep-merged field by field, the prefab's own components applied last.
     */
    private static JsonNode mergedComponent(Path prefabConfig, String component) throws IOException {
        JsonNode config = MAPPER.readTree(Files.readString(prefabConfig));
        ObjectNode merged = MAPPER.createObjectNode();

        JsonNode templates = config.get("templates");
        if (templates != null) {
            for (JsonNode template : templates) {
                // Template references are full paths from the repository root as of 2026-08-01.
                Path path = repoRoot.resolve(template.asText());
                if (!Files.exists(path)) continue;
                JsonNode components = MAPPER.readTree(Files.readString(path)).get("components");
                if (components != null && components.has(component)) {
                    deepMerge(merged, (ObjectNode) components.get(component));
                }
            }
        }
        JsonNode own = config.get("components");
        if (own != null && own.has(component)) {
            deepMerge(merged, (ObjectNode) own.get(component));
        }
        return merged.isEmpty() ? null : merged;
    }

    private static void deepMerge(ObjectNode target, ObjectNode source) {
        Iterator<Map.Entry<String, JsonNode>> fields = source.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            JsonNode existing = target.get(field.getKey());
            if (existing != null && existing.isObject() && field.getValue().isObject()) {
                deepMerge((ObjectNode) existing, (ObjectNode) field.getValue());
            } else {
                target.set(field.getKey(), field.getValue());
            }
        }
    }

    private static List<Path> prefabConfigs() throws IOException {
        try (Stream<Path> walk = Files.walk(repoRoot.resolve("assets/entities/prefabs"))) {
            return walk.filter(p -> p.getFileName().toString().equals("config.json")).sorted().toList();
        }
    }
}
