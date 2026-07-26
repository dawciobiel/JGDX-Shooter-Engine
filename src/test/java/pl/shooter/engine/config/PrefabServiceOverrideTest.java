package pl.shooter.engine.config;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Covers {@link PrefabService#withOverrides}, the merge behind per-instance component overrides. */
class PrefabServiceOverrideTest {

    @SuppressWarnings("unchecked")
    private static Map<String, Object> child(Map<String, Object> parent, String key) {
        Object value = parent.get(key);
        assertInstanceOf(Map.class, value, "Expected a nested map under '" + key + "'");
        return (Map<String, Object>) value;
    }

    private static Map<String, Object> components() {
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("maxHealth", 100);
        health.put("currentHealth", 100);

        Map<String, Object> components = new LinkedHashMap<>();
        components.put("Health", health);
        components.put("AI", new LinkedHashMap<>(Map.of("aggroRange", 300)));
        return components;
    }

    @Test
    void testOverrideReplacesOnlyTheGivenFields() {
        Map<String, Object> merged = PrefabService.withOverrides(components(),
                Map.of("Health", Map.of("maxHealth", 250)));

        Map<String, Object> health = child(merged, "Health");
        assertEquals(250, health.get("maxHealth"), "Overridden field wins");
        assertEquals(100, health.get("currentHealth"), "Untouched field survives the merge");
        assertEquals(300, child(merged, "AI").get("aggroRange"), "Untouched component survives the merge");
    }

    @Test
    void testOverrideAddsComponentMissingFromPrefab() {
        Map<String, Object> merged = PrefabService.withOverrides(components(),
                Map.of("LootDrop", Map.of("prefab", "entities/prefabs/PICKUP_medkit_std/config.json")));

        assertEquals("entities/prefabs/PICKUP_medkit_std/config.json", child(merged, "LootDrop").get("prefab"));
        assertEquals(3, merged.size());
    }

    @Test
    void testPrefabComponentsAreNotMutated() {
        // Prefabs are cached and shared by every instance, so the merge must leave them untouched.
        Map<String, Object> prefab = components();

        PrefabService.withOverrides(prefab, Map.of("Health", Map.of("maxHealth", 250), "LootDrop", Map.of("chance", 1.0)));

        assertEquals(100, child(prefab, "Health").get("maxHealth"));
        assertFalse(prefab.containsKey("LootDrop"));
    }

    @Test
    void testListsAndScalarsAreReplacedNotMerged() {
        Map<String, Object> prefab = new HashMap<>();
        prefab.put("Inventory", new LinkedHashMap<>(Map.of("weapons", List.of("a", "b"))));

        Map<String, Object> merged = PrefabService.withOverrides(prefab, Map.of("Inventory", Map.of("weapons", List.of("c"))));

        assertEquals(List.of("c"), child(merged, "Inventory").get("weapons"));
    }

    @Test
    void testNullArgumentsAreTolerated() {
        assertTrue(PrefabService.withOverrides(null, null).isEmpty());
        assertEquals(2, PrefabService.withOverrides(components(), null).size());
        assertEquals(1, PrefabService.withOverrides(null, Map.of("Health", Map.of("maxHealth", 250))).size());
    }
}
