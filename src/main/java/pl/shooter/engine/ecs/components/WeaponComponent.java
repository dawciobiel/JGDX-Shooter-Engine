package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import pl.shooter.engine.ecs.Component;

import java.util.List;

/**
 * Stores operational weapon data. 
 * Fully data-driven, replacing the old WeaponPrefab.
 */
public class WeaponComponent implements Component {
    public String id;
    public String name;
    
    // Stats
    public float fireRate = 0.5f;      
    public float spread = 2.0f;        
    public int magazineSize = 10;     
    public boolean isAutomatic = false;
    public float reloadTime = 1.5f;  
    public float recoil = 1.0f;

    // Decoupled Ammo Info
    public List<String> allowedAmmoCategories;
    
    @JsonIgnore
    public AmmoComponent activeAmmo; 
    @JsonIgnore
    public float lastShotTime;
    @JsonIgnore
    public int magazineAmmo;     
    @JsonIgnore
    public float reloadTimer = 0;    
    @JsonIgnore
    public boolean isReloading = false;
    
    // Visuals & Audio
    public String iconPath;
    public String muzzleFlashParticle;
    public String shootSound;
    public String reloadSound;
    public String emptySound;

    public String projectilePrefabPath; // Path to projectile prefab to spawn

    public WeaponComponent() {}
}
