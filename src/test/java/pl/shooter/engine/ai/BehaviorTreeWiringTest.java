package pl.shooter.engine.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the wiring between {@code .tree} files and the prefabs that are supposed to use them.
 * <p>
 * Written because of {@code zombie_marksman.tree}: a complete, sensible behaviour tree that
 * <b>no prefab referenced</b>. Nothing failed — {@code AISystem} skips only entities that
 * <em>have</em> a {@code BehaviorTree} component, so the marksman silently fell back to the legacy
 * path and did the opposite of what its own tree described. It wandered, then charged the player.
 * A file can be correct, committed, and completely inert; that is the bug class this test covers.
 * <p>
 * It also guards the subtler trap found while fixing it: {@code DecisionSystem} is registered
 * <em>after</em> {@code BehaviorTreeSystem} in {@code PlayState}, and it begins by resetting
 * {@code IntentComponent.wantsToShoot} to false before recomputing it from its own range band. So a
 * {@code Decision} with a {@code SHOOT} action does not merely duplicate a tree's {@code shoot}
 * node — it <b>overrides</b> it every frame, and the tree's carefully chosen ranges never apply.
 * <p>
 * Note what is <em>not</em> forbidden: carrying both components. {@code ENEMY_spider_robot} has a
 * {@code Decision} with {@code SHOOT} and a tree that only chases — shooting comes from the
 * decision, movement from the tree, and they compose. The five melee zombies are the same shape via
 * {@code templates/combat/melee_basic.json}. Only the overlap is a defect.
 */
class BehaviorTreeWiringTest {

    private static final Path AI_DIR = Paths.get("assets/entities/ai");
    private static final Path PREFAB_DIR = Paths.get("assets/entities/prefabs");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * Trees that deliberately have no prefab yet, each with the reason.
     * <p>
     * Kept as an explicit list rather than dropping the check, for the same reason
     * {@code AssetReferenceConsistencyTest} keeps its accepted gaps: an assertion that is red from
     * the first run gets switched off, and then the next orphan goes unnoticed too.
     */
    private static final Map<String, String> ACCEPTED_ORPHANS = Map.of(
            "spider_robot_boss.tree",
            "boss variant designed (alertAllies range 1500, melee under 150, shoot to 1000) but no "
            + "ENEMY_spider_robot_boss prefab exists yet — see docs/tasks.md",

            // Found by this very test, which is the point of it. ENEMY_zombie_runner points at the
            // generic zombie_standard.tree instead, so it does not alert allies today. Wiring it is a
            // balance change, not wiring — left as the owner's call rather than slipped in here.
            "zombie_runner.tree",
            "ENEMY_zombie_runner runs zombie_standard.tree instead; switching it would add "
            + "alertAllies range 400 and lower the flee threshold from 20 to 15 — a gameplay "
            + "decision, see docs/tasks.md");

    private static List<Path> treeFiles() throws IOException {
        try (Stream<Path> walk = Files.walk(AI_DIR)) {
            return walk.filter(p -> p.toString().endsWith(".tree")).sorted().toList();
        }
    }

    private static List<Path> prefabFiles() throws IOException {
        try (Stream<Path> walk = Files.walk(PREFAB_DIR)) {
            return walk.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
    }

    /** Every {@code treePaths} entry in every prefab, mapped back to the prefab that declares it. */
    private static Map<String, String> referencedTrees() throws IOException {
        Map<String, String> referenced = new LinkedHashMap<>();
        for (Path prefab : prefabFiles()) {
            JsonNode tree = MAPPER.readTree(prefab.toFile())
                    .path("components").path("BehaviorTree").path("treePaths");
            for (JsonNode path : tree) {
                referenced.put(path.asText(), prefab.toString());
            }
        }
        return referenced;
    }

    /**
     * Component names a prefab ends up with, including the ones its templates contribute.
     * <p>
     * {@code Decision} usually arrives from {@code templates/combat/melee_basic.json}, not from the
     * prefab itself, so reading only the prefab's own {@code components} block would miss it.
     */
    private static JsonNode mergedDecision(Path prefab) throws IOException {
        JsonNode root = MAPPER.readTree(prefab.toFile());
        List<JsonNode> decisions = new ArrayList<>();
        for (JsonNode templatePath : root.path("templates")) {
            Path template = Paths.get(templatePath.asText());
            if (!Files.exists(template)) continue;
            JsonNode fromTemplate = MAPPER.readTree(template.toFile()).path("components").path("Decision");
            if (!fromTemplate.isMissingNode()) decisions.add(fromTemplate);
        }
        JsonNode own = root.path("components").path("Decision");
        if (!own.isMissingNode()) decisions.add(own);
        if (decisions.isEmpty()) return MAPPER.nullNode();
        // The union of action types across template and prefab. Over-reporting is the safe
        // direction here: a guard test should not miss an overlap because of merge semantics.
        var merged = MAPPER.createArrayNode();
        for (JsonNode decision : decisions) decision.path("actions").forEach(merged::add);
        return merged;
    }

    /** Action types a tree performs directly, e.g. {@code shoot} or {@code melee} as a task line. */
    private static Set<String> treeTasks(Path tree) throws IOException {
        Set<String> tasks = new LinkedHashSet<>();
        for (String raw : Files.readAllLines(tree)) {
            String line = raw.trim();
            // Skip comments and the import block: "import shoot:\"...\"" declares the alias, it
            // does not invoke it. Only an actual task line means the tree performs the action.
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("import ")) continue;
            String head = line.split("\\s+")[0];
            tasks.add(head);
        }
        return tasks;
    }

    @Test
    void everyReferencedTreeExistsAndIsAFullPath() throws IOException {
        List<String> problems = new ArrayList<>();
        referencedTrees().forEach((path, prefab) -> {
            if (!path.startsWith("assets/")) {
                problems.add(path + " in " + prefab + " is not a full path from the repository root");
            }
            if (!Files.exists(Paths.get(path))) {
                problems.add(path + " in " + prefab + " does not exist");
            }
        });
        assertTrue(problems.isEmpty(), "Broken BehaviorTree references:\n  " + String.join("\n  ", problems));
    }

    @Test
    void everyTreeFileIsUsedBySomePrefab() throws IOException {
        Set<String> referenced = referencedTrees().keySet();
        Set<String> orphans = new TreeSet<>();
        for (Path tree : treeFiles()) {
            String asReference = tree.toString();
            String fileName = tree.getFileName().toString();
            // Modules are composed into other trees by path, so they show up as references too.
            if (referenced.contains(asReference)) continue;
            if (ACCEPTED_ORPHANS.containsKey(fileName)) continue;
            orphans.add(asReference);
        }
        assertTrue(orphans.isEmpty(),
                "These .tree files are not referenced by any prefab, so they never run — the exact\n"
                + "state zombie_marksman.tree was in. Wire them or add them to ACCEPTED_ORPHANS\n"
                + "with a reason:\n  " + String.join("\n  ", orphans));
    }

    @Test
    void noPrefabTakesTheSameActionFromBothATreeAndADecision() throws IOException {
        List<String> conflicts = new ArrayList<>();
        for (Path prefab : prefabFiles()) {
            JsonNode treePaths = MAPPER.readTree(prefab.toFile())
                    .path("components").path("BehaviorTree").path("treePaths");
            if (treePaths.isMissingNode() || treePaths.isEmpty()) continue;

            Set<String> tasks = new LinkedHashSet<>();
            for (JsonNode path : treePaths) {
                Path tree = Paths.get(path.asText());
                if (Files.exists(tree)) tasks.addAll(treeTasks(tree));
            }

            for (JsonNode action : mergedDecision(prefab)) {
                String type = action.path("type").asText("").toLowerCase();
                if (!type.isEmpty() && tasks.contains(type)) {
                    conflicts.add(prefab + ": tree performs '" + type + "' and Decision also declares "
                                  + type.toUpperCase() + ", so DecisionSystem — which runs after "
                                  + "BehaviorTreeSystem and resets the intent flags — wins and the "
                                  + "tree's ranges are dead");
                }
            }
        }
        assertTrue(conflicts.isEmpty(), "Overlapping AI action sources:\n  " + String.join("\n  ", conflicts));
    }

    @Test
    void theMarksmanActuallyHoldsItsDistance() throws IOException {
        // The regression this test was written for. Before the fix the prefab had no BehaviorTree at
        // all, so these three assertions each fail on their own for a different reason.
        Path prefab = PREFAB_DIR.resolve("ENEMY_zombie_marksman_std/config.json");
        JsonNode components = MAPPER.readTree(prefab.toFile()).path("components");

        JsonNode treePaths = components.path("BehaviorTree").path("treePaths");
        assertEquals(1, treePaths.size(), "the marksman must be wired to exactly one tree");
        assertEquals("assets/entities/ai/zombie_marksman.tree", treePaths.get(0).asText());

        Set<String> tasks = treeTasks(Paths.get(treePaths.get(0).asText()));
        assertTrue(tasks.contains("kite"), "without kite it stands still or charges, and is no marksman");
        assertTrue(tasks.contains("shoot"), "a marksman that does not shoot is just a slow zombie");

        // CanSeePlayer gates the whole branch on ai.detectRange, so a detectRange below the kite
        // band would leave it wandering while well inside its own firing range.
        assertTrue(components.path("AI").path("detectRange").asDouble() >= 550,
                "detectRange must cover the kite band, or the tree's shooting branch never opens");
    }
}
