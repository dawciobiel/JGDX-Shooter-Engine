package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Component representing the active state of the player's combat equipment.
 * Acts as an aggregator for the Inventory.
 */
public class ActiveWeaponState implements Component {
    // ID of the weapon prefab or its unique ID
    public String activeWeaponId;
    
    // ID of the currently selected ammo type
    public String activeAmmoId;
}
