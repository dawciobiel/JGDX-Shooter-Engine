package pl.shooter.engine.hud.element;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.InventoryComponent;
import pl.shooter.engine.ecs.components.UsableItemComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.hud.HUDPosition;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SlotListElementTest {
    private EntityManager entityManager;
    private AssetService assetService;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
        assetService = mock(AssetService.class); // getTexture/resolveUIAsset default to null → no GL
    }

    private SlotListElement element(String dataSource, int maxSlots) {
        HUDPosition pos = new HUDPosition(0, 0, "top-left", 0, 0);
        return new SlotListElement("inv", dataSource, pos,
                "horizontal", 48, 6, maxSlots,
                "#FFCC00", "#000000AA", true, true, null, "#FFFFFF",
                entityManager, assetService);
    }

    private Entity playerWithInventory() {
        Entity player = entityManager.createEntity();
        entityManager.addComponent(player, new InventoryComponent());
        return player;
    }

    private WeaponComponent weapon(String name, int magazineAmmo) {
        WeaponComponent w = new WeaponComponent();
        w.id = name;
        w.name = name;
        w.magazineAmmo = magazineAmmo;
        return w;
    }

    private UsableItemComponent medkit(String itemId, String color) {
        UsableItemComponent it = new UsableItemComponent();
        it.itemId = itemId;
        it.name = itemId;
        it.color = color;
        it.effect = UsableItemComponent.Effect.HEAL;
        it.magnitude = 25;
        return it;
    }

    @Test
    void testWeaponSlotsCarryIndexCountAndActive() {
        Entity player = playerWithInventory();
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        inv.weapons.add(weapon("Rifle", 30));
        inv.weapons.add(weapon("Pistol", 12));
        inv.currentWeaponIndex = 1;

        List<HUDSlot> slots = element("player.weapons", 0).buildSlots(player);

        assertEquals(2, slots.size());
        assertEquals(1, slots.get(0).number);
        assertEquals(30, slots.get(0).count);
        assertFalse(slots.get(0).active);
        assertEquals(2, slots.get(1).number);
        assertTrue(slots.get(1).active, "currentWeaponIndex slot must be active");
    }

    @Test
    void testItemSlotsStackAndMarkActive() {
        Entity player = playerWithInventory();
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        inv.addUsable(medkit("medkit", "#33CC33"));
        inv.addUsable(medkit("medkit", "#33CC33"));
        inv.addUsable(medkit("bandage", "#FFFFFF"));
        inv.currentItemIndex = 0;

        List<HUDSlot> slots = element("player.items", 0).buildSlots(player);

        assertEquals(2, slots.size(), "Two distinct item types");
        assertEquals(2, slots.get(0).count, "Medkit stacked to 2");
        assertTrue(slots.get(0).active);
        assertNotNull(slots.get(0).fallbackColor, "Item colour parsed into fallback box");
        assertEquals(1, slots.get(1).count);
    }

    @Test
    void testAmmoSlotsUseShortLabelAndCount() {
        Entity player = playerWithInventory();
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        inv.addAmmo("9mm_regular", 30);

        List<HUDSlot> slots = element("player.ammo", 0).buildSlots(player);

        assertEquals(1, slots.size());
        assertEquals("9MM", slots.get(0).label);
        assertEquals(30, slots.get(0).count);
    }

    @Test
    void testMaxSlotsCapsTheList() {
        Entity player = playerWithInventory();
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        inv.weapons.add(weapon("A", 1));
        inv.weapons.add(weapon("B", 1));
        inv.weapons.add(weapon("C", 1));

        assertEquals(2, element("player.weapons", 2).buildSlots(player).size());
    }

    @Test
    void testItemSlotReappearsAfterConsumeAndRepickup() {
        Entity player = playerWithInventory();
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);

        inv.addUsable(medkit("medkit", "#33CC33"));
        assertEquals(1, element("player.items", 0).buildSlots(player).size());

        inv.consumeActive();
        assertTrue(element("player.items", 0).buildSlots(player).isEmpty(),
                "Slot gone after consuming the last unit");

        inv.addUsable(medkit("medkit", "#33CC33"));
        List<HUDSlot> slots = element("player.items", 0).buildSlots(player);
        assertEquals(1, slots.size(), "Slot must reappear after re-pickup");
        assertNotNull(slots.get(0).fallbackColor, "Re-picked item still renders its colour");
    }

    @Test
    void testNoInventoryYieldsNoSlots() {
        Entity bare = entityManager.createEntity();
        assertTrue(element("player.weapons", 0).buildSlots(bare).isEmpty());
    }
}
