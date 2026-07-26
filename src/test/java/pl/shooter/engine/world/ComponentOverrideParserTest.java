package pl.shooter.engine.world;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ComponentOverrideParserTest {

    @SuppressWarnings("unchecked")
    private static Map<String, Object> child(Map<String, Object> parent, String key) {
        Object value = parent.get(key);
        assertInstanceOf(Map.class, value, "Expected nested overrides under '" + key + "'");
        return (Map<String, Object>) value;
    }

    @Test
    void testParsesComponentAliasAndField() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("comp.LootDrop.prefab", "entities/prefabs/PICKUP_medkit_std/config.json");
        props.put("comp.LootDrop.chance", 0.5f);
        props.put("comp.Health.maxHealth", 250);

        Map<String, Object> overrides = ComponentOverrideParser.parse(props);

        assertEquals(2, overrides.size(), "One entry per component alias");
        Map<String, Object> loot = child(overrides, "LootDrop");
        assertEquals("entities/prefabs/PICKUP_medkit_std/config.json", loot.get("prefab"));
        assertEquals(0.5f, loot.get("chance"));
        assertEquals(250, child(overrides, "Health").get("maxHealth"));
    }

    @Test
    void testIgnoresPropertiesWithoutPrefix() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("role", "ENEMY");
        props.put("prefab", "entities/prefabs/ENEMY_zombie_dodger/config.json");
        props.put("compact", "not an override");

        assertTrue(ComponentOverrideParser.parse(props).isEmpty());
    }

    @Test
    void testParsesNestedFieldPath() {
        Map<String, Object> props = Map.of("comp.Renderer.body.color", "#ff0000");

        Map<String, Object> body = child(child(ComponentOverrideParser.parse(props), "Renderer"), "body");

        assertEquals("#ff0000", body.get("color"));
    }

    @Test
    void testBareAliasYieldsEmptyOverrideMap() {
        // 'comp.Obstacle' with no field adds the component with its default values.
        Map<String, Object> overrides = ComponentOverrideParser.parse(Map.of("comp.Obstacle", ""));

        assertTrue(child(overrides, "Obstacle").isEmpty());
    }

    @Test
    void testBareAliasDoesNotDiscardSiblingFields() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("comp.Health", "");
        props.put("comp.Health.maxHealth", 250);

        assertEquals(250, child(ComponentOverrideParser.parse(props), "Health").get("maxHealth"));
    }

    @Test
    void testSkipsMalformedKeys() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("comp.", "no alias");
        props.put("comp.Health.", "empty field");
        props.put("comp..maxHealth", "empty alias");
        props.put("comp.Health.maxHealth", 250);

        Map<String, Object> overrides = ComponentOverrideParser.parse(props);

        assertEquals(1, overrides.size());
        assertEquals(250, child(overrides, "Health").get("maxHealth"));
    }

    @Test
    void testConflictingPathKeepsFirstValue() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("comp.Health.maxHealth", 250);
        props.put("comp.Health.maxHealth.nested", 1);

        assertEquals(250, child(ComponentOverrideParser.parse(props), "Health").get("maxHealth"));
    }

    @Test
    void testNullOrEmptyPropertiesYieldEmptyMap() {
        assertTrue(ComponentOverrideParser.parse(null).isEmpty());
        assertTrue(ComponentOverrideParser.parse(Map.of()).isEmpty());
    }
}
