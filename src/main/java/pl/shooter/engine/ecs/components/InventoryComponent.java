package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.config.ConfigMapper;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.EntityPrefab;
import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.events.EventBus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stores all weapons and ammunition types available to an entity.
 */
public class InventoryComponent implements Component {
    // Config
    public List<String> startingWeapons = new ArrayList<>();
    public Map<String, Integer> startingAmmo = new HashMap<>();

    // Runtime state
    public List<WeaponComponent> weapons = new ArrayList<>();
    public int currentWeaponIndex = 0;

    // Ammunition (AmmoId -> quantity)
    public Map<String, Integer> ammoCounts = new HashMap<>();

    // Usable consumables (active-slot + cycle), grouped by itemId
    public List<UsableItemComponent> items = new ArrayList<>();
    public Map<String, Integer> itemCounts = new HashMap<>();
    public int currentItemIndex = 0;

    public void addWeapon(WeaponComponent weapon, PrefabService prefabService, ConfigMapper mapper) {
        weapons.add(weapon);
    }

    @JsonIgnore
    public WeaponComponent getActiveWeapon() {
        if (weapons.isEmpty()) return null;
        if (currentWeaponIndex < 0 || currentWeaponIndex >= weapons.size()) currentWeaponIndex = 0;
        return weapons.get(currentWeaponIndex);
    }

    public void nextWeapon(EventBus eventBus, Entity entity) {
        if (weapons.isEmpty()) return;
        eventBus.publish(new pl.shooter.engine.events.IdleSoundEvent(entity, false));
        currentWeaponIndex = (currentWeaponIndex + 1) % weapons.size();
    }

    public void previousWeapon(EventBus eventBus, Entity entity) {
        if (weapons.isEmpty()) return;
        eventBus.publish(new pl.shooter.engine.events.IdleSoundEvent(entity, false));
        currentWeaponIndex = (currentWeaponIndex - 1 + weapons.size()) % weapons.size();
    }

    public void addAmmo(String ammoId, int amount) {
        ammoCounts.put(ammoId, ammoCounts.getOrDefault(ammoId, 0) + amount);
    }

    public int getAmmoCount(String ammoId) {
        return ammoCounts.getOrDefault(ammoId, 0);
    }

    /** Count of the given usable item currently held (by its stacking key). */
    public int usableCountFor(UsableItemComponent item) {
        return item == null ? 0 : itemCounts.getOrDefault(usableKey(item), 0);
    }

    private static String usableKey(UsableItemComponent item) {
        if (item.itemId != null && !item.itemId.isEmpty()) return item.itemId;
        if (item.name != null && !item.name.isEmpty()) return item.name;
        return item.effect.name();
    }

    /** Add one unit of a consumable; items with the same key stack into one slot. */
    public void addUsable(UsableItemComponent item) {
        String key = usableKey(item);
        if (!itemCounts.containsKey(key)) {
            items.add(item);
        }
        itemCounts.put(key, itemCounts.getOrDefault(key, 0) + 1);
    }

    @JsonIgnore
    public UsableItemComponent getActiveUsable() {
        if (items.isEmpty()) return null;
        if (currentItemIndex < 0 || currentItemIndex >= items.size()) currentItemIndex = 0;
        return items.get(currentItemIndex);
    }

    public int getUsableCount(String itemId) {
        return itemCounts.getOrDefault(itemId, 0);
    }

    public void nextItem() {
        if (items.isEmpty()) return;
        currentItemIndex = (currentItemIndex + 1) % items.size();
    }

    public void previousItem() {
        if (items.isEmpty()) return;
        currentItemIndex = (currentItemIndex - 1 + items.size()) % items.size();
    }

    /** Consume one unit of the active item; removes the slot when it reaches zero. */
    public UsableItemComponent consumeActive() {
        UsableItemComponent active = getActiveUsable();
        if (active == null) return null;
        String key = usableKey(active);
        int remaining = itemCounts.getOrDefault(key, 0) - 1;
        if (remaining <= 0) {
            itemCounts.remove(key);
            items.remove(currentItemIndex);
            if (currentItemIndex >= items.size()) currentItemIndex = Math.max(0, items.size() - 1);
        } else {
            itemCounts.put(key, remaining);
        }
        return active;
    }
}
