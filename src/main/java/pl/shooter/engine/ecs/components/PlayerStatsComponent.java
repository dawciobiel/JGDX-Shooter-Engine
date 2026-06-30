package pl.shooter.engine.ecs.components;

import java.util.HashMap;
import java.util.Map;

import pl.shooter.engine.ecs.Component;

/**
 * Basic player progression stats, tracked for every player independently of the
 * optional wave/score mode ({@link ScoreComponent}).
 * 
 * Stats are tracked per-weapon (by weapon ID) and aggregated globally.
 */
public class PlayerStatsComponent implements Component {
    /** Per-weapon statistics (weapon ID -> WeaponStats) */
    public final Map<String, WeaponStats> weaponStats = new HashMap<>();
    
    /** Total number of deaths (global, not per-weapon) */
    public int deaths = 0;
    
    /** Total number of kills (global, not per-weapon) */
    public int kills = 0;

    public PlayerStatsComponent() {}

    /**
     * Get or create stats for a specific weapon.
     */
    public WeaponStats getWeaponStats(String weaponId) {
        return weaponStats.computeIfAbsent(weaponId, k -> new WeaponStats());
    }

    /**
     * Total kills across all weapons.
     */
    public int getKills() {
        return kills;
    }

    /**
     * Total shots fired across all weapons.
     */
    public int getShotsFired() {
        return weaponStats.values().stream().mapToInt(s -> s.shotsFired).sum();
    }

    /**
     * Total shots hit across all weapons.
     */
    public int getShotsHit() {
        return weaponStats.values().stream().mapToInt(s -> s.shotsHit).sum();
    }

    /**
     * Overall accuracy as a ratio in [0, 1]; returns 0 when no shots have been fired.
     */
    public float getAccuracy() {
        int totalShots = getShotsFired();
        return totalShots <= 0 ? 0f : (float) getShotsHit() / totalShots;
    }
}
