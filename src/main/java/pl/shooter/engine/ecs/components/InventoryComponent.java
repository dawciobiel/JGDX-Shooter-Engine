package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.config.ConfigMapper;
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
    public List<WeaponComponent> weapons = new ArrayList<>();
    public int currentWeaponIndex = 0;

    // Ammunition (AmmoCategoryId -> quantity)
    public Map<String, Integer> ammoCounts = new HashMap<>();
    
    public List<AmmoComponent> ammo = new ArrayList<>();
    
    // Tracks which AmmoPrefab.id is currently selected for which category
    public Map<String, String> activeAmmoPerCategory = new HashMap<>();

    public AmmoComponent getAmmoByCategory(String category, PrefabService prefabService, ConfigMapper mapper) {
        for (String ammoId : ammoCounts.keySet()) {
            String path = "entities/prefabs/" + ammoId + "/config.json";
            EntityPrefab ammoPrefab = prefabService.getPrefab(path, "AMMUNITION");
            if (ammoPrefab != null && ammoPrefab.components.containsKey("Ammo")) {
                try {
                    AmmoComponent ac = mapper.map(ammoPrefab.components.get("Ammo"), AmmoComponent.class);
                    if (ac.category != null && ac.category.equalsIgnoreCase(category)) {
                        return ac;
                    }
                } catch (Exception e) {
                    EngineLoggers.COMBAT.error("Error resolving ammo: {}", e.getMessage());
                }
            }
        }
        return null;
    }

    public void addWeapon(WeaponComponent weapon, PrefabService prefabService, ConfigMapper mapper) {
        weapons.add(weapon);

        if (weapon.allowedAmmoTags != null) {
            for (String tag : weapon.allowedAmmoTags) {
                // Parowanie po tagach zamiast po kategorii
                for (AmmoComponent ammoComp : ammo) {
                    // Use explicit configPath instead of building path from ID
                    EntityPrefab ammoPrefab = prefabService.getPrefab(ammoComp.configPath, "AMMUNITION");
                    if (ammoPrefab != null && ammoPrefab.components.containsKey("Ammo")) {
                        try {
                            AmmoComponent ac = mapper.map(ammoPrefab.components.get("Ammo"), AmmoComponent.class);
                            if (ac.tags != null && ac.tags.contains(tag)) {
                                activeAmmoPerCategory.put(tag, ammoComp.id);
                                break;
                            }
                        } catch (Exception e) {
                            EngineLoggers.COMBAT.error("Error pairing ammo: {}", e.getMessage());
                        }
                    }
                }
            }
        }
    }

    @JsonIgnore
    public WeaponComponent getActiveWeapon() {
        if (weapons.isEmpty()) return null;
        if (currentWeaponIndex < 0 || currentWeaponIndex >= weapons.size()) currentWeaponIndex = 0;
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
