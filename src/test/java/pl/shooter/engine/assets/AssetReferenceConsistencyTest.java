package pl.shooter.engine.assets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards every asset path the engine can reach against the files actually in the repository.
 * <p>
 * Three separate bugs shared one mechanism: code or configuration built a path that could not
 * exist, and then quietly did nothing, because the resolvers return {@code null} and callers check
 * for {@code null} and move on — a dead music path in ten maps, an unreachable legacy branch, and a
 * fallback shot sound pointing two directory levels too high. None showed up in tests or logs.
 * <p>
 * The point is the {@link #ACCEPTED_GAPS} list below. Content is deliberately unfinished at this
 * stage (see the priority note in docs/tasks.md), so a plain "everything must resolve" assertion
 * would be red from the first run and get switched off. Every accepted gap is therefore named
 * explicitly with a reason, and anything outside the list fails the build. Adding an entry is meant
 * to be a decision, not a reflex — and each one should carry what would remove it.
 */
class AssetReferenceConsistencyTest {

    /**
     * References that do not resolve today and are accepted, each with the reason and the way out.
     * Keys are the raw reference as written in the configuration or the code.
     */
    private static final Map<String, String> ACCEPTED_GAPS = Map.ofEntries(
            // Missing recordings. The paths are shaped correctly, so dropping the files in is enough.
            Map.entry("assets/audio/ambience/water_loop.wav", "terrain ambience not recorded yet"),
            Map.entry("assets/audio/ambience/mud_loop.wav", "terrain ambience not recorded yet"),
            Map.entry("assets/audio/ambience/metal_loop.wav", "terrain ambience not recorded yet"),
            Map.entry("assets/audio/ambience/fire_loop.wav", "terrain ambience not recorded yet"),
            Map.entry("assets/audio/sfx/traps/trigger.wav", "TRAP trigger sound not recorded yet"),
            // Weapons still being built — prefab exists, assets do not. See docs/tasks.md.
            Map.entry("assets/audio/entities/weapons/c4/reload.wav", "WEAPON_c4_kit unfinished"),
            Map.entry("assets/audio/entities/weapons/c4/empty.wav", "WEAPON_c4_kit unfinished"),
            Map.entry("assets/audio/entities/weapons/grenade_launcher/reload.wav", "WEAPON_grenade_launcher unfinished"),
            Map.entry("assets/audio/entities/weapons/grenade_launcher/empty.wav", "WEAPON_grenade_launcher unfinished"),
            Map.entry("assets/audio/entities/weapons/landmine/reload.wav", "WEAPON_landmine_kit unfinished"),
            Map.entry("assets/audio/entities/weapons/landmine/empty.wav", "WEAPON_landmine_kit unfinished"),
            // Textures for the same three weapons and their projectiles — no atlases, no icons yet.
            Map.entry("assets/data/textures/entities/weapons/c4_kit.atlas", "WEAPON_c4_kit unfinished"),
            Map.entry("assets/data/textures/entities/weapons/grenade_launcher.atlas", "WEAPON_grenade_launcher unfinished"),
            Map.entry("assets/data/textures/entities/weapons/landmine_kit.atlas", "WEAPON_landmine_kit unfinished"),
            Map.entry("assets/ui/icons/c4_kit.png", "WEAPON_c4_kit unfinished; HUD icon, resolved under assets/ui/icons/"),
            Map.entry("assets/ui/icons/grenade_launcher.png", "WEAPON_grenade_launcher unfinished; HUD icon"),
            Map.entry("assets/ui/icons/landmine_kit.png", "WEAPON_landmine_kit unfinished; HUD icon"),
            Map.entry("assets/data/textures/entities/projectiles/c4_charge/c4_charge.atlas", "PROJECTILE_c4_charge unfinished"),
            Map.entry("assets/data/textures/entities/projectiles/grenade_std/grenade_std.atlas", "PROJECTILE_grenade_std unfinished"),
            Map.entry("assets/data/textures/entities/projectiles/landmine/landmine.atlas", "PROJECTILE_landmine unfinished"));

    /** Extensions treated as asset references. */
    private static final List<String> ASSET_EXTENSIONS = List.of(".wav", ".mp3", ".ogg", ".png", ".atlas");


    private static final String ASSETS_ROOT = "assets";

    private static Path repoRoot;

    /** One reference found in the repository, with everything needed to explain a failure. */
    private record Reference(String raw, String origin, List<String> candidates) {
        boolean resolves(Path root) {
            return candidates.stream().anyMatch(c -> Files.exists(root.resolve(c)));
        }
    }

    @BeforeAll
    static void locateRepoRoot() {
        // Gradle runs tests from the project directory, but do not rely on it: walk up until the
        // assets tree and the build script are both in sight.
        Path candidate = Paths.get("").toAbsolutePath();
        while (candidate != null
                && !(Files.isDirectory(candidate.resolve("assets"))
                     && Files.exists(candidate.resolve("settings.gradle.kts")))) {
            candidate = candidate.getParent();
        }
        repoRoot = candidate;
        assertTrue(repoRoot != null, "could not locate the repository root from " + Paths.get("").toAbsolutePath());
    }

    // --- collection -------------------------------------------------------------------------

    private static boolean looksLikeAsset(String value) {
        String lower = value.toLowerCase();
        return ASSET_EXTENSIONS.stream().anyMatch(lower::endsWith);
    }

    /** Mirrors {@code AssetService.resolveAudioPath} with a null map id. */
    private static List<String> audioCandidates(String fileName, String category) {
        return List.of(ASSETS_ROOT + "/audio/" + category + "/global/" + fileName);
    }

    /**
     * Configuration paths follow the same single rule as asset references as of 2026-08-01: a full path
     * from the repository root. {@code ConfigLoader} used to accept either form and prepend
     * {@code assets/} when it was missing, so both forms appeared in the data — 280 references written
     * short against nine written long, with nothing to say which was meant. It now rejects a relative
     * path instead of repairing it.
     */
    private static List<String> configPathCandidates(String value) {
        return List.of(value);
    }

    private static void collectFromJson(JsonNode node, String key, String origin, List<Reference> out) {
        if (node.isObject()) {
            node.fields().forEachRemaining(e -> collectFromJson(e.getValue(), e.getKey(), origin, out));
        } else if (node.isArray()) {
            node.forEach(child -> collectFromJson(child, key, origin, out));
        } else if (node.isTextual() && looksLikeAsset(node.asText())) {
            // One rule: the reference is a full path from the repository root, and it either exists
            // or it does not. Modelling the old three rules meant this test had to know which JSON key
            // a value sat under before it could say where the file should be.
            String value = node.asText();
            out.add(new Reference(value, origin + " (" + key + ")", List.of(value)));
        }
    }

    private static List<Reference> configReferences() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        List<Reference> out = new ArrayList<>();
        List<Path> roots = List.of(
                repoRoot.resolve("assets/entities"),
                repoRoot.resolve("assets/world/maps"),
                repoRoot.resolve("assets/data/configs"));
        for (Path root : roots) {
            if (!Files.isDirectory(root)) continue;
            try (Stream<Path> files = Files.walk(root)) {
                for (Path file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                    JsonNode tree;
                    try {
                        tree = mapper.readTree(file.toFile());
                    } catch (IOException malformed) {
                        continue; // JSON validity is not this test's job
                    }
                    collectFromJson(tree, null, repoRoot.relativize(file).toString(), out);
                }
            }
        }
        return out;
    }

    /**
     * Prefab and template references — {@code entities/...} paths, which the loaders resolve by
     * prepending {@code assets/} when it is not already there.
     * <p>
     * Collected separately from the asset scan above because of where they sit in the document. A
     * prefab path can be an object <b>key</b>, not a value: {@code startingEquipment.ammo} is a map
     * from prefab path to amount, and {@link #collectFromJson} only ever looks at values. That is
     * exactly how {@code "PICKUP_9mm_std/config.png"} — a {@code .png} extension on a prefab — sat in
     * the {@code template} map, the file every new map is copied from. Template lists are missed for
     * the other reason: they end in {@code .json}, which is not an asset extension.
     * <p>
     * Both failures are silent. A bad prefab path leaves the ammo simply absent, and
     * {@code PrefabService.loadPrefabRaw} logs one line and returns {@code null} for a bad template,
     * which the caller skips with {@code if (template != null)} — so the entity quietly loses every
     * component that template carried.
     */
    private static List<Reference> prefabReferences() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        List<Reference> out = new ArrayList<>();
        List<Path> roots = List.of(
                repoRoot.resolve("assets/entities"),
                repoRoot.resolve("assets/world/maps"),
                repoRoot.resolve("assets/data/configs"));
        for (Path root : roots) {
            if (!Files.isDirectory(root)) continue;
            try (Stream<Path> files = Files.walk(root)) {
                for (Path file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                    JsonNode tree;
                    try {
                        tree = mapper.readTree(file.toFile());
                    } catch (IOException malformed) {
                        continue;
                    }
                    collectPrefabPaths(tree, repoRoot.relativize(file).toString(), out);
                }
            }
        }
        out.addAll(tmxPrefabReferences());
        return out;
    }

    /**
     * Prefab paths carried by map files as Tiled object properties.
     * <p>
     * These are the ones nothing checked. A JSON walk does not reach them, so 44 references across 15
     * {@code .tmx} files stayed relative through the migration and only surfaced when the game refused
     * to load them — {@code ConfigLoader} logged every one. A regex is enough here: the value sits in a
     * {@code value="..."} attribute, and Tiled's own {@code source="..."} attributes are deliberately
     * left alone, being relative to the map file rather than to the repository root.
     */
    private static List<Reference> tmxPrefabReferences() throws IOException {
        List<Reference> out = new ArrayList<>();
        Path maps = repoRoot.resolve("assets/world/maps");
        if (!Files.isDirectory(maps)) return out;
        Pattern value = Pattern.compile("value=\"([^\"]*\\.(?:json|tmx|tree))\"");
        try (Stream<Path> files = Files.walk(maps)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".tmx")).toList()) {
                Matcher matcher = value.matcher(Files.readString(file));
                while (matcher.find()) {
                    String raw = matcher.group(1);
                    if (!looksLikePrefabPath(raw)) continue;
                    out.add(new Reference(raw, repoRoot.relativize(file) + " (tmx property)",
                            configPathCandidates(raw)));
                }
            }
        }
        return out;
    }

    private static boolean looksLikePrefabPath(String value) {
        return value.startsWith("entities/") || value.startsWith(ASSETS_ROOT + "/entities/");
    }

    /** Unlike {@link #collectFromJson}, this inspects field <b>names</b> as well as values. */
    private static void collectPrefabPaths(JsonNode node, String origin, List<Reference> out) {
        if (node.isObject()) {
            node.fields().forEachRemaining(e -> {
                if (looksLikePrefabPath(e.getKey())) {
                    out.add(new Reference(e.getKey(), origin + " (key)", configPathCandidates(e.getKey())));
                }
                collectPrefabPaths(e.getValue(), origin, out);
            });
        } else if (node.isArray()) {
            node.forEach(child -> collectPrefabPaths(child, origin, out));
        } else if (node.isTextual() && looksLikePrefabPath(node.asText())) {
            out.add(new Reference(node.asText(), origin, configPathCandidates(node.asText())));
        }
    }

    private static final Pattern AUDIO_CALL =
            Pattern.compile("resolveAudioPath\\(\\s*\"([^\"]+)\"\\s*,\\s*\"([^\"]+)\"");
    private static final Pattern GENERIC_CALL =
            Pattern.compile("resolvePath\\(\\s*\"([^\"]+)\"");

    /**
     * Paths baked into Java sources. These matter most: a schema cannot check them, and all three
     * bugs that motivated this test were of exactly this kind.
     */
    private static List<Reference> codeReferences() throws IOException {
        List<Reference> out = new ArrayList<>();
        Path sources = repoRoot.resolve("src/main/java");
        try (Stream<Path> files = Files.walk(sources)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                String origin = repoRoot.relativize(file).toString();

                Matcher audio = AUDIO_CALL.matcher(source);
                while (audio.find()) {
                    String fileName = audio.group(1);
                    if (!looksLikeAsset(fileName)) continue;
                    out.add(new Reference(fileName, origin + " (resolveAudioPath)",
                            audioCandidates(fileName, audio.group(2))));
                }

                Matcher generic = GENERIC_CALL.matcher(source);
                while (generic.find()) {
                    String value = generic.group(1);
                    if (!looksLikeAsset(value)) continue;
                    out.add(new Reference(value, origin + " (resolvePath)", configPathCandidates(value)));
                }
            }
        }
        return out;
    }

    // --- assertions -------------------------------------------------------------------------

    @Test
    void everyPrefabAndTemplateReferenceExists() throws IOException {
        List<Reference> all = prefabReferences();
        assertFalse(all.isEmpty(), "collected no prefab references at all — the scan is broken");

        List<String> broken = all.stream()
                .filter(r -> !r.resolves(repoRoot))
                .map(r -> "  " + r.origin() + ": \"" + r.raw() + "\"")
                .distinct()
                .sorted()
                .toList();

        // No ACCEPTED_GAPS here, unlike the asset scan: unfinished content explains a missing
        // recording, but never a prefab or template that is referenced and does not exist.
        assertTrue(broken.isEmpty(), () -> """
                %d prefab/template reference(s) point at a file that does not exist:

                %s""".formatted(broken.size(), String.join("\n", broken)));
    }

    /**
     * Every asset reference in the configuration is a full path from the repository root.
     * <p>
     * This is what keeps the single rule single. Three resolvers used to differ by which prefix they
     * guessed — {@code assets/} for one, {@code assets/ui/} for another, a directory from a table keyed
     * by JSON field name for the third — so a reference could not be read without knowing which key it
     * sat under, and several call sites carried their own {@code "icons/" +} fallbacks to cover the
     * difference. All of that collapsed once every value became a full path; the first relative value to
     * come back would make a second rule necessary again, so it fails here instead.
     * <p>
     * Configuration paths are a separate matter and are not covered: {@code templates}, prefab and map
     * references go through {@code ConfigLoader}, which still accepts either form. See
     * {@link #configPathCandidates}.
     */
    @Test
    void everyConfigPathIsAFullPath() throws IOException {
        // Prefab, template and map references, i.e. everything ConfigLoader and PrefabService read.
        // Same rule, same reason: two accepted forms meant neither was wrong and both were used.
        List<String> relative = prefabReferences().stream()
                .filter(r -> !r.raw().startsWith(ASSETS_ROOT + "/"))
                .map(r -> "  " + r.origin() + ": \"" + r.raw() + "\"")
                .sorted()
                .toList();

        assertTrue(relative.isEmpty(),
                () -> relative.size() + " config path(s) are not full paths.\n\n"
                      + "ConfigLoader rejects a path that does not start with \"" + ASSETS_ROOT + "/\".\n\n"
                      + String.join("\n", relative));
    }

    @Test
    void everyAssetReferenceIsAFullPath() throws IOException {
        List<String> relative = configReferences().stream()
                .filter(r -> !r.raw().startsWith(ASSETS_ROOT + "/"))
                .map(r -> "  " + r.origin() + ": \"" + r.raw() + "\"")
                .sorted()
                .toList();

        assertTrue(relative.isEmpty(),
                () -> relative.size() + " asset reference(s) are not full paths.\n\n"
                      + "Every reference must start with \"" + ASSETS_ROOT + "/\" so that one rule "
                      + "resolves all of them: verify the file exists, nothing else.\n\n"
                      + String.join("\n", relative));
    }

    @Test
    void everyAssetReferenceResolvesOrIsAnAcceptedGap() throws IOException {
        List<Reference> all = new ArrayList<>(configReferences());
        all.addAll(codeReferences());
        assertFalse(all.isEmpty(), "collected no references at all — the scan is broken, not the repository");

        List<String> broken = all.stream()
                .filter(r -> !r.resolves(repoRoot))
                .filter(r -> !ACCEPTED_GAPS.containsKey(r.raw()))
                .map(r -> "  " + r.origin() + ": \"" + r.raw() + "\" — looked for " + r.candidates())
                .distinct()
                .sorted()
                .toList();

        assertTrue(broken.isEmpty(), () -> """
                %d asset reference(s) point at a file that does not exist.

                Either add the file, fix the path, or — if the gap is deliberate — add the reference \
                to ACCEPTED_GAPS in this test with a reason.

                %s""".formatted(broken.size(), String.join("\n", broken)));
    }

    /**
     * Files that exist only so a weapon is not silent, each a byte-for-byte copy of what it borrows.
     * <p>
     * The mirror of {@link #ACCEPTED_GAPS}: that list holds references with no file, this one holds
     * files with no recording of their own. Both exist because the honest state of an unfinished weapon
     * has to be written down somewhere a test can read it — a placeholder is indistinguishable from
     * finished work by inspection, which is the whole problem with placeholders.
     * <p>
     * These three lost their previous stand-in when the shot sound moved onto the projectile. Before
     * that, their declared paths were missing, the existence check failed, and the shared default gunshot
     * played instead; afterwards {@code SoundSystem} stops once the projectile has spoken, so the same
     * missing file meant silence. Copying the default to where each weapon already points restores the
     * sound without a fallback branch in the engine, and means replacing a placeholder is a file
     * operation rather than a config change.
     */
    private static final Map<String, String> PLACEHOLDER_COPIES = Map.ofEntries(
            Map.entry("assets/audio/entities/weapons/grenade_launcher/shoot.wav",
                    "WEAPON_grenade_launcher unfinished; a launcher should thump, not crack"),
            Map.entry("assets/audio/entities/weapons/c4/place.wav",
                    "WEAPON_c4_kit unfinished; planting a charge should click, not fire"),
            Map.entry("assets/audio/entities/weapons/landmine/place.wav",
                    "WEAPON_landmine_kit unfinished; arming a mine should click, not fire"));

    /** What every entry in {@link #PLACEHOLDER_COPIES} is a copy of. */
    private static final String BORROWED_FROM = "assets/audio/entities/weapons/shoot.wav";

    @Test
    void placeholdersAreStillPlaceholders() throws IOException {
        // Fires the moment a real recording lands, which is the point: the entry then has to go, and
        // whoever dropped the file in gets told so instead of leaving a stale note behind. The opposite
        // failure — a placeholder quietly becoming the permanent sound of a weapon because nobody
        // remembered it was borrowed — is the one this catches.
        byte[] borrowed = Files.readAllBytes(repoRoot.resolve(BORROWED_FROM));

        Set<String> replaced = new LinkedHashSet<>();
        Set<String> vanished = new LinkedHashSet<>();
        for (String path : PLACEHOLDER_COPIES.keySet()) {
            Path file = repoRoot.resolve(path);
            if (!Files.exists(file)) {
                vanished.add(path);
            } else if (!Arrays.equals(Files.readAllBytes(file), borrowed)) {
                replaced.add(path);
            }
        }

        assertTrue(vanished.isEmpty(),
                () -> "these placeholders are gone, so their weapons are silent again — either restore"
                        + " them or move the entries back to ACCEPTED_GAPS: " + vanished);
        assertTrue(replaced.isEmpty(),
                () -> "these are no longer copies of " + BORROWED_FROM + ", so a real recording has"
                        + " landed — remove them from PLACEHOLDER_COPIES: " + replaced);
    }

    @Test
    void acceptedGapsAreStillGaps() {
        // Keeps the list honest: once a file lands, its entry has to go, or the list slowly turns
        // into a place where real breakage can hide.
        Set<String> resolvedAnyway = new LinkedHashSet<>();
        for (String raw : ACCEPTED_GAPS.keySet()) {
            boolean exists = Stream.concat(
                            configPathCandidates(raw).stream(),
                            Stream.of(ASSETS_ROOT + "/audio/sfx/global/" + raw))
                    .anyMatch(c -> Files.exists(repoRoot.resolve(c)));
            if (exists) resolvedAnyway.add(raw);
        }

        assertTrue(resolvedAnyway.isEmpty(),
                () -> "these entries now resolve and must be removed from ACCEPTED_GAPS: " + resolvedAnyway);
    }
}
