package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Basic player progression stats, tracked for every player independently of the
 * optional wave/score mode ({@link ScoreComponent}).
 */
public class PlayerStatsComponent implements Component {
    public int kills = 0;
    public int deaths = 0;
    /** Number of shots the player has fired (one per trigger pull). */
    public int shotsFired = 0;
    /** Number of fired shots that connected with a target (bounded by shotsFired). */
    public int shotsHit = 0;

    public PlayerStatsComponent() {}

    /**
     * Accuracy as a ratio in [0, 1]; returns 0 when no shots have been fired.
     */
    public float getAccuracy() {
        return shotsFired <= 0 ? 0f : (float) shotsHit / shotsFired;
    }
}
