package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;
import java.util.List;
import java.util.Map;

/**
 * Component defining weapon capabilities and firing modes.
 */
public class WeaponComponent implements Component {
    public String id;
    public String name;
    public float fireRate;
    public float spread;
    public int magazineSize;
    public int magazineAmmo;
    public boolean isAutomatic;
    public float recoil;
    public String iconPath;
    public String muzzleFlashParticle;
    public String shootSound;
    public String reloadSound;
    public String emptySound;
    public float reloadTime;
    
    // Config: Allowed ammo categories
    public List<String> allowedAmmoCategories;
    
    // Map of trigger mode ("primary", "alt") to projectile prefab path
    public Map<String, String> fireModes;
    
    // Runtime transient data
    public float lastShotTime;
    public float reloadTimer;
    public boolean isReloading;
    public AmmoComponent activeAmmo;
}
