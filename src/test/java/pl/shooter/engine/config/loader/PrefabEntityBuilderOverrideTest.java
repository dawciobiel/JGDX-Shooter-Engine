package pl.shooter.engine.config.loader;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.models.EntityPrefab;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.EntityRole;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.LootDropComponent;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * End-to-end check of per-instance component overrides: from the override map a Tiled object
 * produces, through prefab resolution, to the components sitting on the built entity.
 */
class PrefabEntityBuilderOverrideTest {

    private static final String PREFAB_PATH = "assets/entities/prefabs/ENEMY_test/config.json";

    private EntityManager entityManager;
    private PrefabService prefabService;
    private PrefabEntityBuilder builder;

    @BeforeEach
    void setUp() {
        EntityPrefab prefab = new EntityPrefab();
        prefab.type = EntityRole.ENEMY.name();
        prefab.components = new LinkedHashMap<>();
        prefab.components.put("Health", new LinkedHashMap<>(Map.of("hp", 100, "maxHp", 100, "corpseDuration", 10)));

        ConfigService configService = mock(ConfigService.class);
        when(configService.loadAssetConfig(anyString(), eq(EntityPrefab.class))).thenReturn(prefab);

        entityManager = new EntityManager();
        prefabService = new PrefabService(configService);
        builder = new PrefabEntityBuilder(EntityRole.ENEMY.name(), entityManager, prefabService, new EngineConfig());
    }

    private ConfigNode node() {
        ConfigNode node = new ConfigNode(new HashMap<String, Object>());
        node.setPath(PREFAB_PATH);
        return node;
    }

    @Test
    void testOverrideChangesOnlyTheGivenField() {
        Map<String, Object> overrides = Map.of("Health", Map.of("hp", 250));

        Entity entity = builder.build(node(), null, overrides);

        HealthComponent health = entityManager.getComponent(entity, HealthComponent.class);
        assertEquals(250f, health.hp, "Overridden field wins");
        assertEquals(100f, health.maxHp, "Field absent from the override keeps the prefab value");
        assertEquals(10f, health.corpseDuration);
    }

    @Test
    void testOverrideAddsComponentMissingFromPrefab() {
        // The map author gives this one unit a loot drop; the prefab (shared by the whole type) has none.
        Map<String, Object> overrides = Map.of("LootDrop",
                Map.of("prefab", "entities/prefabs/PICKUP_medkit_std/config.json", "chance", "0.5"));

        Entity entity = builder.build(node(), null, overrides);

        LootDropComponent loot = entityManager.getComponent(entity, LootDropComponent.class);
        assertNotNull(loot, "Override introduces a component the prefab does not define");
        assertEquals("entities/prefabs/PICKUP_medkit_std/config.json", loot.prefab);
        // Untyped Tiled properties arrive as strings — Jackson coerces them to the field type.
        assertEquals(0.5f, loot.chance);
    }

    @Test
    void testBareAliasAddsComponentWithDefaults() {
        Entity entity = builder.build(node(), null, Map.of("LootDrop", Map.of()));

        LootDropComponent loot = entityManager.getComponent(entity, LootDropComponent.class);
        assertNotNull(loot);
        assertEquals(1.0f, loot.chance, "Defaults from the component class");
        assertNull(loot.prefab);
    }

    @Test
    void testOverridesDoNotLeakIntoOtherInstances() {
        // Prefabs are cached and shared, so an override on one unit must not affect the next spawn.
        builder.build(node(), null, Map.of("Health", Map.of("hp", 250), "LootDrop", Map.of("chance", 0.25)));

        Entity plain = builder.build(node(), null, null);

        assertEquals(100f, entityManager.getComponent(plain, HealthComponent.class).hp);
        assertNull(entityManager.getComponent(plain, LootDropComponent.class));
    }

    @Test
    void testUnknownAliasIsSkippedWithoutFailingTheEntity() {
        Entity entity = builder.build(node(), null, Map.of("NoSuchComponent", Map.of("value", 1)));

        assertNotNull(entity);
        assertEquals(100f, entityManager.getComponent(entity, HealthComponent.class).hp,
                "The rest of the prefab still builds");
    }
}
