package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Defines the aiming profile for a weapon.
 * The 'profile' string is used to look up crosshair assets.
 */
public class AimProfileComponent implements Component {
    public String profile = "default"; // pistol, rifle, sniper, etc.

    public AimProfileComponent() {}
    public AimProfileComponent(String profile) {
        this.profile = profile;
    }
}
