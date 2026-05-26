package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Single source of truth for the weapon's current state,
 * including magazine and reserve ammunition.
 */
public class WeaponStateComponent implements Component {
    public int magazineAmmo;
    public int reserveAmmo;
    public boolean isReloading;
    public float reloadTimer;

    public WeaponStateComponent() {}

    public WeaponStateComponent(int magazineAmmo, int reserveAmmo) {
        this.magazineAmmo = magazineAmmo;
        this.reserveAmmo = reserveAmmo;
        this.isReloading = false;
        this.reloadTimer = 0f;
    }
}
