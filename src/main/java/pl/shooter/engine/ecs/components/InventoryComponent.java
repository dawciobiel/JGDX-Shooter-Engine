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

    public AmmoComponent getAmmoByCategory(String category, PrefabService prefabService, ObjectMapper mapper) {
        for (String ammoId : ammoCounts.keySet()) {
            EntityPrefab ammoPrefab = prefabService.getPrefab(ammoId, "AMMUNITION");
            if (ammoPrefab != null && ammoPrefab.components.containsKey("Ammo")) {
                try {
                    AmmoComponent ac = mapper.treeToValue(ammoPrefab.components.get("Ammo"), AmmoComponent.class);
                    if (ac.category != null && ac.category.equalsIgnoreCase(category)) {
                        return ac;
                    }
                } catch (Exception e) {
                    System.err.println("[InventoryComponent] Error resolving ammo: " + e.getMessage());
                }
            }
        }
        return null;
    }

    public void addWeapon(WeaponComponent weapon, PrefabService prefabService, ObjectMapper mapper) {
        weapons.add(weapon);
        System.err.println("[DEBUG] [Inventory] Dodaję broń: " + weapon.id + " (kat: " + weapon.allowedAmmoCategories + ")");
        System.err.println("[DEBUG] [Inventory] Aktualna amunicja w ekwipunku: " + ammoCounts.keySet());
        
        if (weapon.allowedAmmoCategories != null) {
            for (String category : weapon.allowedAmmoCategories) {
                if (!activeAmmoPerCategory.containsKey(category)) {
                    for (String ammoId : ammoCounts.keySet()) {
                        EntityPrefab ammoPrefab = prefabService.getPrefab(ammoId, "AMMUNITION");
                        if (ammoPrefab != null && ammoPrefab.components.containsKey("Ammo")) {
                            try {
                                AmmoComponent ac = mapper.treeToValue(ammoPrefab.components.get("Ammo"), AmmoComponent.class);
                                System.err.println("[DEBUG] [Inventory] Sprawdzam: " + ammoId + " (kat: " + ac.category + ") vs " + category);
                                if (ac.category != null && ac.category.equalsIgnoreCase(category)) {
                                    activeAmmoPerCategory.put(category, ammoId);
                                    System.err.println("[DEBUG] [Inventory] DOPASOWANO: " + ammoId + " do " + category);
                                    break;
                                }
                            } catch (Exception e) {
                                System.err.println("[InventoryComponent] Error checking ammo category: " + e.getMessage());
                            }
                        }
                    }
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
        System.out.println("[DEBUG] [Inventory] Dodaję " + amount + " amunicji typu: " + ammoId);
        ammoCounts.put(ammoId, ammoCounts.getOrDefault(ammoId, 0) + amount);
        System.out.println("[DEBUG] [Inventory] Nowy stan " + ammoId + ": " + ammoCounts.get(ammoId));
    }

    public int getAmmoCount(String ammoId) {
        return ammoCounts.getOrDefault(ammoId, 0);
    }
}
