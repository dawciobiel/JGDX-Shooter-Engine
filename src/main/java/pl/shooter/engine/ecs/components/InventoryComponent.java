package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.EntityPrefab;
import pl.shooter.engine.ecs.Component;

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
    @JsonIgnore
    public List<WeaponComponent> weapons = new ArrayList<>();
    @JsonIgnore
    public int currentWeaponIndex = 0;

    // Ammunition (AmmoCategoryId -> quantity)
    @JsonIgnore
    public Map<String, Integer> ammoCounts = new HashMap<>();
    
    // Tracks which AmmoPrefab.id is currently selected for which category
    public Map<String, String> activeAmmoPerCategory = new HashMap<>();

    public AmmoComponent getActiveAmmo(String category, PrefabService prefabService, ObjectMapper mapper) {
        String ammoId = activeAmmoPerCategory.get(category);
        if (ammoId == null) return null;
        
        EntityPrefab prefab = prefabService.getPrefab("ammunitions/" + ammoId);
        if (prefab != null && prefab.components.containsKey("Ammo")) {
            try {
                return mapper.treeToValue(prefab.components.get("Ammo"), AmmoComponent.class);
            } catch (Exception e) {
                System.err.println("[InventoryComponent] Error resolving ammo: " + e.getMessage());
            }
        }
        return null;
    }

    public void addWeapon(WeaponComponent weapon) {
        weapons.add(weapon);
        // Auto-select ammo if not set
        if (!weapon.allowedAmmoCategories.isEmpty()) {
            String category = weapon.allowedAmmoCategories.get(0);
            if (!activeAmmoPerCategory.containsKey(category)) {
                for (String ammoId : ammoCounts.keySet()) {
                    // This is a naive heuristic: just find any ammo that matches category
                    // Could be improved later
                    activeAmmoPerCategory.put(category, ammoId);
                    break;
                }
            }
        }
    }

    public WeaponComponent getActiveWeapon() {
        if (weapons.isEmpty()) return null;
        return weapons.get(currentWeaponIndex);
    }

    public void nextWeapon() {
        if (weapons.isEmpty()) return;
        currentWeaponIndex = (currentWeaponIndex + 1) % weapons.size();
    }

    public void previousWeapon() {
        if (weapons.isEmpty()) return;
        currentWeaponIndex = (currentWeaponIndex - 1 + weapons.size()) % weapons.size();
    }

    public void addAmmo(String ammoId, int amount) {
        ammoCounts.put(ammoId, ammoCounts.getOrDefault(ammoId, 0) + amount);
    }

    public int getAmmoCount(String ammoId) {
        return ammoCounts.getOrDefault(ammoId, 0);
    }
}
