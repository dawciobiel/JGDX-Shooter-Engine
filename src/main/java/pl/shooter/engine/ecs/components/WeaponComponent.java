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
    public List<String> allowedAmmoTags; // Used for validation (does weapon support this ammo?)
    public String activeAmmoId;          // The current ammo type selected by the player
    public Map<String, String> fireModes; // Trigger -> Projectile path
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
    public float reloadTime = 2.0f; // Default
    public boolean autoReload = false;
    public float maxRange = 400f; // Default range
    
    // Runtime transient data
    public float lastShotTime;
    public float reloadTimer;
    public boolean isReloading;
}
