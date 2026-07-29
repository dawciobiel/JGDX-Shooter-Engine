package pl.shooter.engine.ecs.systems;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.input.GameAction;
import pl.shooter.engine.input.InputMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ItemPickupSystemTest {
    private EntityManager entityManager;
    private EventBus eventBus;
    private InputMapper inputMapper;
    private EntityFactory entityFactory;
    private GameplayConfig gameplayConfig;
    private ItemPickupSystem system;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
        eventBus = new EventBus();
        inputMapper = mock(InputMapper.class);
        entityFactory = mock(EntityFactory.class);
        gameplayConfig = new GameplayConfig();
        system = new ItemPickupSystem(entityManager, eventBus, inputMapper, entityFactory, gameplayConfig);
    }

    private Entity createPlayer() {
        Entity player = entityManager.createEntity();
        entityManager.addComponent(player, new PlayerComponent());
        entityManager.addComponent(player, new TransformComponent(0, 0));
        entityManager.addComponent(player, new InventoryComponent());
        return player;
    }

    @Test
    void theItemIsStillReadableWhenThePickupEventIsDelivered() {
        // The crux of per-item pickup sounds, and easy to undo by accident: removeEntity drops
        // components synchronously, so publishing after it leaves a listener nothing to read and every
        // pickup falls silent again. Asserted from inside the handler because that is the only moment
        // the ordering is observable — a test that publishes the event itself cannot see it.
        Entity player = createPlayer();

        Entity groundItem = entityManager.createEntity();
        entityManager.addComponent(groundItem, new TransformComponent(10, 0));
        entityManager.addComponent(groundItem, new AmmoPickupComponent("9mm_regular", 30));
        SoundComponent sound = new SoundComponent();
        sound.addSound(SoundComponent.Action.PICKUP, "assets/audio/entities/pickups/9mm_std/pickup.wav");
        entityManager.addComponent(groundItem, sound);

        List<String> heard = new java.util.ArrayList<>();
        eventBus.subscribe(pl.shooter.engine.events.PickupEvent.class, event -> {
            assertNotNull(event.item, "the event must carry the item, not only the picker");
            SoundComponent onItem = entityManager.getComponent(event.item, SoundComponent.class);
            assertNotNull(onItem, "the item was already removed by the time the event was delivered");
            heard.add(onItem.pick(SoundComponent.Action.PICKUP));
        });

        when(inputMapper.isJustPressed(GameAction.PICKUP_ITEM)).thenReturn(true);
        system.update(0.016f);

        assertEquals(List.of("assets/audio/entities/pickups/9mm_std/pickup.wav"), heard);
        assertNull(entityManager.getComponent(groundItem, SoundComponent.class),
                "the item should still be removed, just after the event rather than before");
    }

    @Test
    void testPickupWeaponAddsToInventoryAndAutoEquips() {
        Entity player = createPlayer();

        Entity groundWeapon = entityManager.createEntity();
        entityManager.addComponent(groundWeapon, new TransformComponent(10, 0));
        WeaponComponent weapon = new WeaponComponent();
        weapon.id = "glock_17";
        entityManager.addComponent(groundWeapon, weapon);

        when(inputMapper.isJustPressed(GameAction.PICKUP_ITEM)).thenReturn(true);

        system.update(0.016f);

        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        assertEquals(1, inv.weapons.size(), "Weapon should be added to inventory");
        assertEquals(0, inv.currentWeaponIndex, "Picked up weapon should become active");
        assertSame(weapon, entityManager.getComponent(player, WeaponComponent.class), "Active weapon should be held by the player");
        assertFalse(entityManager.hasComponent(groundWeapon, TransformComponent.class), "Ground weapon entity should be removed");
    }

    @Test
    void testPickupWeaponWithoutAutoEquipKeepsCurrentSelection() {
        gameplayConfig.autoEquipOnPickup = false;
        Entity player = createPlayer();
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        WeaponComponent existing = new WeaponComponent();
        existing.id = "knife";
        inv.weapons.add(existing);
        inv.currentWeaponIndex = 0;

        Entity groundWeapon = entityManager.createEntity();
        entityManager.addComponent(groundWeapon, new TransformComponent(5, 0));
        WeaponComponent weapon = new WeaponComponent();
        weapon.id = "glock_17";
        entityManager.addComponent(groundWeapon, weapon);

        when(inputMapper.isJustPressed(GameAction.PICKUP_ITEM)).thenReturn(true);

        system.update(0.016f);

        assertEquals(2, inv.weapons.size());
        assertEquals(0, inv.currentWeaponIndex, "Selection should not change when autoEquip is disabled");
    }

    @Test
    void testPickupAmmoIncreasesReserve() {
        Entity player = createPlayer();
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);

        Entity ammo = entityManager.createEntity();
        entityManager.addComponent(ammo, new TransformComponent(8, 0));
        entityManager.addComponent(ammo, new AmmoPickupComponent("9mm_regular", 30));

        when(inputMapper.isJustPressed(GameAction.PICKUP_ITEM)).thenReturn(true);

        system.update(0.016f);

        assertEquals(30, inv.getAmmoCount("9mm_regular"));
        assertFalse(entityManager.hasComponent(ammo, TransformComponent.class), "Ammo entity should be removed");
    }

    @Test
    void testEnemyWeaponIsNotPickedUp() {
        Entity player = createPlayer();

        Entity enemy = entityManager.createEntity();
        entityManager.addComponent(enemy, new TransformComponent(10, 0));
        entityManager.addComponent(enemy, new AIComponent());
        entityManager.addComponent(enemy, new WeaponComponent());

        when(inputMapper.isJustPressed(GameAction.PICKUP_ITEM)).thenReturn(true);

        system.update(0.016f);

        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        assertTrue(inv.weapons.isEmpty(), "Enemy-held weapon must not be picked up");
        assertTrue(entityManager.hasComponent(enemy, WeaponComponent.class));
    }

    @Test
    void testDropActiveWeaponSpawnsGroundEntity() {
        Entity player = createPlayer();
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        WeaponComponent weapon = new WeaponComponent();
        weapon.id = "glock_17";
        weapon.magazineAmmo = 7;
        inv.weapons.add(weapon);
        inv.currentWeaponIndex = 0;
        entityManager.addComponent(player, weapon);

        when(inputMapper.isJustPressed(GameAction.DROP_ITEM)).thenReturn(true);

        system.update(0.016f);

        assertTrue(inv.weapons.isEmpty(), "Weapon should be removed from inventory");
        assertFalse(entityManager.hasComponent(player, WeaponComponent.class), "Player should no longer hold a weapon");

        List<Entity> groundWeapons = entityManager.getEntitiesWithComponents(WeaponComponent.class, TransformComponent.class);
        assertEquals(1, groundWeapons.size(), "Exactly one dropped weapon should exist in the world");
        Entity ground = groundWeapons.get(0);
        assertNotEquals(player, ground);
        TransformComponent gt = entityManager.getComponent(ground, TransformComponent.class);
        assertEquals(24f, gt.x, 0.001f, "Weapon should be dropped in front of the player");
    }
}
