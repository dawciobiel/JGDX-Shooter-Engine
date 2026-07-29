package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import org.slf4j.Logger;
import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.EntityRole;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.PickupEvent;
import pl.shooter.engine.input.GameAction;
import pl.shooter.engine.input.InputMapper;
import pl.shooter.engine.logging.EngineLoggers;

import java.util.List;

/**
 * Handles manual picking up and dropping of items (weapons, ammo, health) by the player.
 *
 * <p>Pickup grabs the nearest pickup-able world entity within {@link #PICKUP_RADIUS}.
 * Drop ejects the player's active weapon as a world entity that can be picked up again.
 * Whether a picked-up weapon is auto-selected is controlled by
 * {@link GameplayConfig#autoEquipOnPickup}.</p>
 */
public class ItemPickupSystem extends GameSystem {
    private static final Logger logger = EngineLoggers.ECS;

    /** Maximum distance (world units) at which an item can be picked up. */
    private static final float PICKUP_RADIUS = 48f;
    /** Distance in front of the player at which a dropped item is placed. */
    private static final float DROP_DISTANCE = 24f;

    private final EventBus eventBus;
    private final InputMapper inputMapper;
    private final EntityFactory entityFactory;
    private final GameplayConfig gameplayConfig;

    public ItemPickupSystem(EntityManager entityManager, EventBus eventBus, InputMapper inputMapper,
                            EntityFactory entityFactory, GameplayConfig gameplayConfig) {
        super(entityManager);
        this.eventBus = eventBus;
        this.inputMapper = inputMapper;
        this.entityFactory = entityFactory;
        this.gameplayConfig = gameplayConfig;
    }

    @Override
    public void update(float deltaTime) {
        boolean wantsPickup = inputMapper.isJustPressed(GameAction.PICKUP_ITEM);
        boolean wantsDrop = inputMapper.isJustPressed(GameAction.DROP_ITEM);
        if (!wantsPickup && !wantsDrop) return;

        List<Entity> players = entityManager.getEntitiesWithComponents(
                PlayerComponent.class, TransformComponent.class);

        for (Entity player : players) {
            HealthComponent health = entityManager.getComponent(player, HealthComponent.class);
            if (health != null && health.isDead) continue;

            if (wantsDrop) dropActiveWeapon(player);
            if (wantsPickup) pickupNearestItem(player);
        }
    }

    private void pickupNearestItem(Entity player) {
        TransformComponent pt = entityManager.getComponent(player, TransformComponent.class);

        Entity nearest = null;
        float nearestDistSq = PICKUP_RADIUS * PICKUP_RADIUS;

        for (Entity item : entityManager.getEntitiesWithComponents(TransformComponent.class)) {
            if (!isPickupable(item)) continue;

            TransformComponent it = entityManager.getComponent(item, TransformComponent.class);
            float dx = pt.x - it.x;
            float dy = pt.y - it.y;
            float distSq = dx * dx + dy * dy;
            if (distSq <= nearestDistSq) {
                nearestDistSq = distSq;
                nearest = item;
            }
        }

        if (nearest != null) {
            collect(player, nearest);
        }
    }

    private boolean isPickupable(Entity item) {
        if (entityManager.hasComponent(item, PlayerComponent.class)) return false;
        if (entityManager.hasComponent(item, AIComponent.class)) return false;
        if (entityManager.hasComponent(item, ProjectileComponent.class)) return false;
        if (entityManager.hasComponent(item, AttachedToComponent.class)) return false;

        return entityManager.hasComponent(item, WeaponComponent.class)
                || entityManager.hasComponent(item, AmmoPickupComponent.class)
                || entityManager.hasComponent(item, HealthPickupComponent.class)
                || entityManager.hasComponent(item, UsableItemComponent.class);
    }

    private void collect(Entity player, Entity item) {
        WeaponComponent weapon = entityManager.getComponent(item, WeaponComponent.class);
        if (weapon != null) {
            InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
            if (inv == null) return; // Player cannot carry weapons without an inventory

            inv.weapons.add(weapon);
            if (gameplayConfig.autoEquipOnPickup) {
                inv.currentWeaponIndex = inv.weapons.size() - 1;
                entityManager.addComponent(player, inv.getActiveWeapon());
            }
            logger.debug("Player picked up weapon {} (autoEquip={})", weapon.id, gameplayConfig.autoEquipOnPickup);
            // Published before removal: the event carries the item so its own pickup sound can be
            // read, and removeEntity drops components synchronously. SoundSystem is the only
            // subscriber, so nothing else can be surprised by the item still existing here.
            eventBus.publish(new PickupEvent(player, item));
            entityManager.removeEntity(item);
            return;
        }

        UsableItemComponent usable = entityManager.getComponent(item, UsableItemComponent.class);
        if (usable != null) {
            InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
            if (inv != null) inv.addUsable(usable);
            eventBus.publish(new PickupEvent(player, item));
            entityManager.removeEntity(item);
            return;
        }

        AmmoPickupComponent ammo = entityManager.getComponent(item, AmmoPickupComponent.class);
        if (ammo != null) {
            InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
            if (inv != null) inv.addAmmo(ammo.ammoId, ammo.amount);
            eventBus.publish(new PickupEvent(player, item));
            entityManager.removeEntity(item);
            return;
        }

        HealthPickupComponent healthPickup = entityManager.getComponent(item, HealthPickupComponent.class);
        if (healthPickup != null) {
            HealthComponent health = entityManager.getComponent(player, HealthComponent.class);
            if (health != null) health.hp = Math.min(health.maxHp, health.hp + healthPickup.amount);
            eventBus.publish(new PickupEvent(player, item));
            entityManager.removeEntity(item);
        }
    }

    private void dropActiveWeapon(Entity player) {
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        if (inv == null || inv.weapons.isEmpty()) return;

        int index = inv.currentWeaponIndex;
        if (index < 0 || index >= inv.weapons.size()) index = 0;
        WeaponComponent dropped = inv.weapons.remove(index);

        if (inv.currentWeaponIndex >= inv.weapons.size()) {
            inv.currentWeaponIndex = Math.max(0, inv.weapons.size() - 1);
        }

        TransformComponent pt = entityManager.getComponent(player, TransformComponent.class);
        float rad = pt.rotation * MathUtils.degreesToRadians;
        float dropX = pt.x + MathUtils.cos(rad) * DROP_DISTANCE;
        float dropY = pt.y + MathUtils.sin(rad) * DROP_DISTANCE;

        spawnDroppedWeapon(dropped, dropX, dropY);
        refreshHeldWeapon(player, inv);

        logger.debug("Player dropped weapon {}", dropped.id);
    }

    private void spawnDroppedWeapon(WeaponComponent dropped, float x, float y) {
        if (dropped.sourcePrefab != null) {
            Entity ground = entityFactory.instantiate(EntityRole.OBJECT, dropped.sourcePrefab, x, y);
            if (ground != null) {
                WeaponComponent gwc = entityManager.getComponent(ground, WeaponComponent.class);
                if (gwc != null) {
                    gwc.magazineAmmo = dropped.magazineAmmo;
                    gwc.sourcePrefab = dropped.sourcePrefab;
                }
                return;
            }
        }

        // Fallback: reuse the dropped component on a minimal, visible world entity.
        Entity ground = entityManager.createEntity();
        entityManager.addComponent(ground, new TransformComponent(x, y));
        entityManager.addComponent(ground, dropped);
        entityManager.addComponent(ground, new ObjectRendererComponent(new Color(0.8f, 0.8f, 0.2f, 1f), 8f, true));
        if (dropped.name != null) entityManager.addComponent(ground, new NameComponent(dropped.name));
    }

    private void refreshHeldWeapon(Entity player, InventoryComponent inv) {
        if (inv.weapons.isEmpty()) {
            entityManager.removeComponent(player, WeaponComponent.class);
        } else {
            entityManager.addComponent(player, inv.getActiveWeapon());
        }
    }
}
