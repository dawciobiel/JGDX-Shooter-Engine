package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Defines where a weapon is held relative to the entity center.
 */
public class WeaponMountComponent implements Component {
    public float holdX;
    public float holdY;

    public WeaponMountComponent() {}

    public WeaponMountComponent(float holdX, float holdY) {
        this.holdX = holdX;
        this.holdY = holdY;
    }
}
