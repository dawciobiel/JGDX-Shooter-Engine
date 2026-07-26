package pl.shooter.engine.ecs.systems;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.InventoryComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.UsableItemComponent;
import pl.shooter.engine.input.GameAction;
import pl.shooter.engine.input.InputMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsableItemSystemTest {
    private EntityManager entityManager;
    private InputMapper inputMapper;
    private UsableItemSystem system;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
        inputMapper = mock(InputMapper.class);
        system = new UsableItemSystem(entityManager, inputMapper);
    }

    private Entity createPlayer(float hp, float maxHp) {
        Entity player = entityManager.createEntity();
        entityManager.addComponent(player, new PlayerComponent());
        entityManager.addComponent(player, new InventoryComponent());
        HealthComponent health = new HealthComponent();
        health.hp = hp;
        health.maxHp = maxHp;
        entityManager.addComponent(player, health);
        return player;
    }

    private UsableItemComponent medkit(int magnitude) {
        UsableItemComponent item = new UsableItemComponent();
        item.itemId = "medkit";
        item.name = "Medkit";
        item.effect = UsableItemComponent.Effect.HEAL;
        item.magnitude = magnitude;
        return item;
    }

    @Test
    void testUseHealsAndConsumesOneUnit() {
        Entity player = createPlayer(50f, 100f);
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        inv.addUsable(medkit(25));

        when(inputMapper.isJustPressed(GameAction.USE_ITEM)).thenReturn(true);

        system.update(0.016f);

        HealthComponent health = entityManager.getComponent(player, HealthComponent.class);
        assertEquals(75f, health.hp, 0.001f, "Medkit should heal by its magnitude");
        assertTrue(inv.items.isEmpty(), "Single medkit should be removed after use");
        assertEquals(0, inv.getUsableCount("medkit"), "Count should drop to zero");
    }

    @Test
    void testHealIsCappedAtMaxHp() {
        Entity player = createPlayer(90f, 100f);
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        inv.addUsable(medkit(25));

        when(inputMapper.isJustPressed(GameAction.USE_ITEM)).thenReturn(true);

        system.update(0.016f);

        assertEquals(100f, entityManager.getComponent(player, HealthComponent.class).hp, 0.001f);
    }

    @Test
    void testUseAtFullHealthDoesNotConsumeItem() {
        Entity player = createPlayer(100f, 100f);
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        inv.addUsable(medkit(25));

        when(inputMapper.isJustPressed(GameAction.USE_ITEM)).thenReturn(true);

        system.update(0.016f);

        assertEquals(1, inv.getUsableCount("medkit"), "Item must not be wasted when already at full health");
    }

    @Test
    void testUseWithEmptyInventoryIsNoop() {
        Entity player = createPlayer(50f, 100f);

        when(inputMapper.isJustPressed(GameAction.USE_ITEM)).thenReturn(true);

        assertDoesNotThrow(() -> system.update(0.016f));
        assertEquals(50f, entityManager.getComponent(player, HealthComponent.class).hp, 0.001f);
    }

    @Test
    void testPickingUpSameItemStacks() {
        Entity player = createPlayer(50f, 100f);
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        inv.addUsable(medkit(25));
        inv.addUsable(medkit(25));

        assertEquals(1, inv.items.size(), "Same item id should occupy a single slot");
        assertEquals(2, inv.getUsableCount("medkit"), "Count should reflect both units");
    }

    @Test
    void testItemNextCyclesActiveSlot() {
        Entity player = createPlayer(50f, 100f);
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        inv.addUsable(medkit(25));
        UsableItemComponent bandage = medkit(10);
        bandage.itemId = "bandage";
        bandage.name = "Bandage";
        inv.addUsable(bandage);

        assertEquals("medkit", inv.getActiveUsable().itemId, "First added item is active");

        when(inputMapper.isJustPressed(GameAction.ITEM_NEXT)).thenReturn(true);
        system.update(0.016f);

        assertEquals("bandage", inv.getActiveUsable().itemId, "ITEM_NEXT should switch the active slot");
    }
}
