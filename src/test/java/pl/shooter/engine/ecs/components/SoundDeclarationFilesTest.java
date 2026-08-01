package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.config.JsonService;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the sound declarations that actually ship, in every prefab and template.
 * <p>
 * The mapper is configured to ignore unknown properties, so {@code minIntervall} or {@code chanse} in
 * a config file costs nothing at load time and silently leaves the limit at its default — a limit that
 * quietly stops limiting, which is the failure mode this audio work keeps running into. Templates are
 * fragments with no top-level {@code type}, so {@code entity.schema.json} cannot validate them either;
 * this test is what covers them.
 */
class SoundDeclarationFilesTest {

    /** Field names {@link SoundDefinition} will actually read from a config file. */
    private static final Set<String> KNOWN_FIELDS = Arrays.stream(SoundDefinition.class.getDeclaredFields())
            .filter(f -> Modifier.isPublic(f.getModifiers()) && !Modifier.isStatic(f.getModifiers()))
            .map(Field::getName)
            .collect(Collectors.toSet());

    private static final Set<String> KNOWN_ACTIONS = Arrays.stream(SoundComponent.Action.values())
            .map(Enum::name)
            .collect(Collectors.toSet());

    private static final ObjectMapper MAPPER = JsonService.getMapper();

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
        assertTrue(repoRoot != null, "could not locate the repository root from " + Paths.get("").toAbsolutePath());
    }

    /** One declared action, with the file it came from, so a failure names something openable. */
    private record Declaration(Path file, String action, JsonNode body) {
        String where() {
            return file.getFileName() + " / " + action;
        }
    }

    private static List<Declaration> declarations() throws IOException {
        List<Declaration> found = new ArrayList<>();
        for (Path file : configFiles()) {
            collect(MAPPER.readTree(Files.readAllBytes(file)), file, found);
        }
        return found;
    }

    private static List<Path> configFiles() throws IOException {
        try (Stream<Path> tree = Files.walk(repoRoot.resolve("assets/entities"))) {
            return tree.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
    }

    /** Walks the whole document rather than a fixed depth: prefabs and templates nest differently. */
    private static void collect(JsonNode node, Path file, List<Declaration> out) {
        if (node.isObject()) {
            JsonNode actions = node.path("Sound").path("actions");
            if (actions.isObject()) {
                for (Iterator<Map.Entry<String, JsonNode>> it = actions.fields(); it.hasNext(); ) {
                    Map.Entry<String, JsonNode> entry = it.next();
                    out.add(new Declaration(file, entry.getKey(), entry.getValue()));
                }
            }
            node.forEach(child -> collect(child, file, out));
        } else if (node.isArray()) {
            node.forEach(child -> collect(child, file, out));
        }
    }

    @Test
    void theShippedConfigsAreActuallyBeingChecked() throws IOException {
        // Guards the test itself: a change to how prefabs nest components could make the walk above
        // find nothing, and every assertion below would then pass by vacuum.
        assertTrue(declarations().size() >= 3,
                "found no sound declarations to check — the config walk is probably broken");
    }

    @Test
    void everyDeclaredActionNameExists() throws IOException {
        for (Declaration declaration : declarations()) {
            // An unknown name does not degrade to a missing sound: ConfigMapper catches the mapping
            // failure and returns null, so the entity loses its whole component set.
            assertTrue(KNOWN_ACTIONS.contains(declaration.action()),
                    declaration.where() + " is not a SoundComponent.Action");
        }
    }

    @Test
    void everyDeclaredFieldIsOneTheEngineReads() throws IOException {
        for (Declaration declaration : declarations()) {
            for (Iterator<String> it = declaration.body().fieldNames(); it.hasNext(); ) {
                String field = it.next();
                assertTrue(KNOWN_FIELDS.contains(field),
                        declaration.where() + " declares '" + field + "', which SoundDefinition does not read"
                                + " — known fields: " + KNOWN_FIELDS);
            }
        }
    }

    @Test
    void everyDeclarationNamesAtLeastOneRecording() throws IOException {
        for (Declaration declaration : declarations()) {
            JsonNode paths = declaration.body().path("paths");
            assertTrue(paths.isArray() && !paths.isEmpty(),
                    declaration.where() + " declares no paths, so the action would be silent");
        }
    }

    @Test
    void declaredValuesAreInTheRangesTheSchemaPromises() throws IOException {
        for (Declaration declaration : declarations()) {
            String where = declaration.where();
            JsonNode body = declaration.body();

            if (body.has("chance")) {
                double chance = body.get("chance").asDouble();
                assertTrue(chance > 0 && chance <= 1,
                        where + " has chance " + chance + "; 0 would be a declaration that never plays");
            }
            if (body.has("minInterval")) {
                assertTrue(body.get("minInterval").asDouble() >= 0, where + " has a negative minInterval");
            }
            if (body.has("pitchVariation")) {
                double variation = body.get("pitchVariation").asDouble();
                assertTrue(variation >= 0 && variation <= 0.5,
                        where + " has pitchVariation " + variation + ", outside the documented 0..0.5");
            }
        }
    }

    /** Weapons that have no magazine, so no dry-fire click and no reload apply to them. */
    private static final Set<String> BLADED = Set.of("WEAPON_knife_wz98", "WEAPON_machete_karczownik");

    private static final String WEAPON_SOUND_TEMPLATE = "assets/entities/templates/sounds/shooting_weapon_base.json";

    /** Sounds every weapon has, blades included: today just the pickup. */
    private static final String ANY_WEAPON_SOUND_TEMPLATE = "assets/entities/templates/sounds/weapon_base.json";

    @Test
    void everyFiringWeaponInheritsTheSharedSoundTemplate() throws IOException {
        // The template is the single place the default dry-fire click and reload live. A new weapon
        // prefab that forgets it is silent on both, and silence is not something a log will mention —
        // which is how ten of the fifteen weapons came to be that way in the first place.
        List<String> missing = new ArrayList<>();
        for (Path dir : prefabDirs("WEAPON_")) {
            String name = dir.getFileName().toString();
            if (BLADED.contains(name)) continue;
            if (!Files.readString(dir.resolve("config.json")).contains(WEAPON_SOUND_TEMPLATE)) {
                missing.add(name);
            }
        }

        assertTrue(missing.isEmpty(),
                "these weapons do not inherit " + WEAPON_SOUND_TEMPLATE + ", so they have no default"
                        + " click or reload: " + missing);
    }

    @Test
    void everyWeaponInheritsThePickupSoundTemplate() throws IOException {
        // Unlike the click and the reload, this one applies to blades too — picking up a machete is
        // still picking something up. Hence two templates: weapon_base for what every weapon has,
        // shooting_weapon_base for what only a firing weapon has.
        List<String> missing = new ArrayList<>();
        for (Path dir : prefabDirs("WEAPON_")) {
            if (!Files.readString(dir.resolve("config.json")).contains(ANY_WEAPON_SOUND_TEMPLATE)) {
                missing.add(dir.getFileName().toString());
            }
        }

        assertTrue(missing.isEmpty(), "these weapons make no sound when picked up: " + missing);
    }

    @Test
    void everyPickupPrefabDeclaresItsOwnSound() throws IOException {
        // There is no global pickup sound any more, so a prefab that declares nothing is silent. That
        // is deliberate — a shared fallback quietly covering for a missing declaration is what made
        // every pickup in the game sound identical in the first place — and this is what keeps it safe.
        List<String> missing = new ArrayList<>();
        for (Path dir : prefabDirs("PICKUP_")) {
            String config = Files.readString(dir.resolve("config.json"));
            if (!config.contains("\"PICKUP\"")) missing.add(dir.getFileName().toString());
        }

        assertTrue(missing.isEmpty(), "these pickups are silent when collected: " + missing);
    }

    /** Projectiles fired by something that pulls a trigger, so a shot sound applies to them. */
    private static final Set<String> PROJECTILES_WITHOUT_A_SHOT = Set.of(
            // The flamethrower holds a sustained loop on the weapon instead, and SoundSystem returns on
            // isSustained before it ever looks at the projectile.
            "PROJECTILE_flame");

    @Test
    void everyProjectileDeclaresTheSoundOfBeingFired() throws IOException {
        // The shot sound moved onto the projectile, which means a projectile prefab that declares
        // nothing is the new way for a weapon to go quiet — and it does so without falling back, because
        // SoundSystem stops once the projectile has spoken. Blades were the last two to be silent here,
        // deliberately, until their recordings arrived; nothing should join them unnoticed.
        List<String> missing = new ArrayList<>();
        for (Path dir : prefabDirs("PROJECTILE_")) {
            String name = dir.getFileName().toString();
            if (PROJECTILES_WITHOUT_A_SHOT.contains(name)) continue;

            String config = Files.readString(dir.resolve("config.json"));
            // Either declared here or inherited: the four calibre variants get theirs through
            // PROJECTILE_bullet_std, the rest through the shared template.
            boolean declares = config.contains("\"SHOOT\"")
                    || config.contains("sounds/projectile_shot_base.json")
                    || config.contains("PROJECTILE_bullet_std");
            if (!declares) missing.add(name);
        }

        assertTrue(missing.isEmpty(), "these projectiles are fired silently: " + missing);
    }

    private static List<Path> prefabDirs(String prefix) throws IOException {
        try (Stream<Path> dirs = Files.list(repoRoot.resolve("assets/entities/prefabs"))) {
            return dirs.filter(Files::isDirectory)
                    .filter(p -> p.getFileName().toString().startsWith(prefix))
                    .sorted()
                    .toList();
        }
    }

    @Test
    void theSharedWeaponSoundsPointAtFilesThatExist() throws IOException {
        // Resolved through resolveByConfigKey, which takes an assets/-prefixed value as written.
        JsonNode weapon = MAPPER.readTree(Files.readAllBytes(repoRoot.resolve(WEAPON_SOUND_TEMPLATE)))
                .path("components").path("Weapon");

        for (String key : List.of("emptySound", "reloadSound")) {
            String path = weapon.path(key).asText(null);
            assertTrue(path != null && !path.isBlank(), WEAPON_SOUND_TEMPLATE + " declares no " + key);
            assertTrue(Files.exists(repoRoot.resolve(path)), key + " points at a missing file: " + path);
        }
    }

    @Test
    void whatTheFilesSayIsWhatTheComponentGets() throws IOException {
        // The checks above read the JSON directly; this one goes through Jackson, so the two together
        // catch a field that is spelled correctly but not actually wired up for deserialisation.
        Path template = repoRoot.resolve("assets/entities/templates/sounds/zombie_base.json");
        JsonNode components = MAPPER.readTree(Files.readAllBytes(template)).path("components").path("Sound");

        SoundComponent component = MAPPER.convertValue(components, SoundComponent.class);
        SoundDefinition hit = component.definition(SoundComponent.Action.HIT);
        SoundDefinition melee = component.definition(SoundComponent.Action.MELEE);

        assertEquals(0.12f, hit.minInterval, 0.0001f, "the HIT cadence floor did not survive deserialisation");
        assertEquals(0.7f, melee.chance, 0.0001f, "the MELEE probability did not survive deserialisation");
    }
}
