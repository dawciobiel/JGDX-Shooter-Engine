package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Stores the current combat intentions for any entity (Player or AI).
 */
public class IntentComponent implements Component {
    public boolean wantsToShoot = false;
    public boolean wantsToReload = false;
    public boolean wantsToMelee = false;
    public float targetX = 0f;
    public float targetY = 0f;

    public IntentComponent() {}
}
