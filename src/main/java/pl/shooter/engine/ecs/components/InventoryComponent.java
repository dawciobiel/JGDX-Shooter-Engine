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
}
