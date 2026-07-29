package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.annotation.JsonIgnore;
import pl.shooter.engine.ecs.Component;
import java.util.Map;
import java.util.HashMap;

/**
 * Component defining weapon capabilities and firing modes.
 */
public class WeaponComponent implements Component {
    public enum AttackType {
        PROJECTILE, RAYCAST, CONTINUOUS, LIGHTNING
    }

    public AttackType attackType = AttackType.PROJECTILE;

    public String id;
    public String name;
    /** Prefab path this weapon was instantiated from. Used to re-create the weapon as a world pickup when dropped. */
    public String sourcePrefab;
    public String ammoId;
    public java.util.List<String> allowedAmmoTags;
    public String activeAmmoId;
    /**
     * Per-mode settings read by the fire paths: {@code primary} (projectile prefab), {@code damage},
     * {@code laserColor}.
     * <p>
     * Initialised empty rather than left null because every fire path dereferences it directly, while
     * null-checking only the values inside. The knife and the machete are the only prefabs that declare
     * no {@code fireModes} at all, and they were also the only weapons that could never fire — so the
     * NullPointerException hiding here had nothing to trip it. Fixing their ammunition without this
     * would have crashed on the first swing.
     */
    public Map<String, String> fireModes = new HashMap<>();
    public float fireRate;
    public float spread;
    public int magazineSize;
    public int magazineAmmo;
    public int reserveAmmo;
    /**
     * Whether firing depletes the magazine. {@code false} makes the weapon inexhaustible while still
     * naming an {@link #ammoId} — a blade, whose ammunition is the blade itself.
     * <p>
     * Separate from {@code ammoId} on purpose, so every weapon keeps the same shape: the id says
     * <em>what</em> strikes the target, which is what damage statistics can later be grouped by, and
     * this flag says whether striking uses something up. Deriving "inexhaustible" from a missing
     * {@code ammoId} instead would have made blades the one weapon class with no ammunition type, and
     * {@code EntityFactory} already treats a missing id as a misconfiguration worth warning about.
     */
    public boolean consumesAmmo = true;

    public boolean isAutomatic;
    public float recoil;
    public String iconPath;
    public String muzzleFlashParticle;
    public Map<String, Float> muzzleOffset;
    public String shootSound;
    public String reloadSound;
    public String emptySound;
    public String idleSound;
    public float reloadTime = 2.0f;
    public boolean autoReload = false;
    public float maxRange = 400f;
    public float chainRadius = 100f;
    public int maxChainTargets = 0;
    public float shakeIntensity = 5.0f;
    public float shakeDuration = 0.15f;
    public float beamWidth = 1.0f;
    public String crosshairPath;
    public boolean isSustained = false; // Whether the shoot sound should loop while firing
    
    // Runtime transient data
    @JsonIgnore public boolean isReadyToShoot = true;
    @JsonIgnore public float lastShotTime;
    @JsonIgnore public float reloadTimer;
    @JsonIgnore public boolean isReloading;
    @JsonIgnore public boolean isSustainedSoundPlaying = false;
    @JsonIgnore public float lastUpdateFrameTime; // Track if we were firing in the last frame

    public boolean canShoot(float currentTime) {
        return !isReloading && magazineAmmo > 0 && (currentTime - lastShotTime) >= fireRate;
    }

    public void triggerShoot(float currentTime) {
        lastShotTime = currentTime;
        if (magazineAmmo > 0) {
            magazineAmmo--;
        }
    }
}
