package pl.shooter.engine.config.models;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * High-level game rules. Loaded from data/configs/game.json.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class GameplayConfig {
    @JsonProperty("showUnitNames")
    public boolean showUnitNames = true;

    @JsonProperty("showPlayerName")
    public boolean showPlayerName = true;

    @JsonProperty("showProjectileNames")
    public boolean showProjectileNames = false;

    @JsonProperty("showProjectileHealthBars")
    public boolean showProjectileHealthBars = false;

    @JsonProperty("showHealthBars")
    public boolean showHealthBars = true;

    @JsonProperty("showDamageNumbers")
    public boolean showDamageNumbers = true;

    @JsonProperty("damageNumberCooldown")
    public float damageNumberCooldown = 0.15f;

    @JsonProperty("enableHitFlash")
    public boolean enableHitFlash = true;

    @JsonProperty("enableCameraShake")
    public boolean enableCameraShake = true;
    
    @JsonProperty("multiKillThreshold")
    public int multiKillThreshold = 3;

    @JsonProperty("multiKillWindow")
    public float multiKillWindow = 3.0f;

    /**
     * Whether taunts are played at all. {@code false} silences every taunt regardless of what
     * entities declare — the switch to reach for when a taunt keeps drowning out whatever you are
     * trying to hear. Sits next to its own thresholds, and alongside {@link #enableHitFlash} and
     * {@link #enableCameraShake}, which are the same kind of "turn this feedback off" toggle.
     */
    @JsonProperty("tauntsEnabled")
    public boolean tauntsEnabled = true;

    /**
     * Kills the player has to score inside {@link #tauntKillWindow} before a taunt is played.
     * <p>
     * Kept apart from {@link #multiKillThreshold} on purpose: the two happen to share a mechanism
     * (a counter and a time window) but are tuned for different things, and in practice the multi-kill
     * values get set to extremes while testing that feature, which would silence taunts as a side
     * effect. A threshold of {@code 1} taunts on every kill, which is how it behaved before this
     * became configurable — and it was too much.
     */
    @JsonProperty("tauntKillThreshold")
    public int tauntKillThreshold = 4;

    /** Seconds the taunt kill streak may span; each kill restarts the countdown. */
    @JsonProperty("tauntKillWindow")
    public float tauntKillWindow = 2.0f;
    
    @JsonProperty("difficulty")
    public Difficulty difficulty = Difficulty.NORMAL;

    @JsonProperty("friendlyFire")
    public boolean friendlyFire = false;

    @JsonProperty("cleanShotOnly")
    public boolean cleanShotOnly = true;

    @JsonProperty("autoEquipOnPickup")
    public boolean autoEquipOnPickup = true;

    /** Score granted for a player kill when the victim has no ScoreValue component (fallback). */
    @JsonProperty("defaultKillScore")
    public int defaultKillScore = 100;

    /** When true, landing a hit on an enemy (not only killing it) awards {@link #hitScore} points. */
    @JsonProperty("scoreOnHit")
    public boolean scoreOnHit = true;

    /** Points awarded per player hit on an enemy when {@link #scoreOnHit} is enabled. */
    @JsonProperty("hitScore")
    public int hitScore = 10;

    /** When true, a floating "+score" popup is shown at the victim on a kill. */
    @JsonProperty("showScorePopup")
    public boolean showScorePopup = true;

    // Enemy loot drop
    @JsonProperty("enemyLootDrop")
    public boolean enemyLootDrop = true;

    /** Chance [0..1] that a player kill drops ammo (default path; when the enemy has no LootDrop override). */
    @JsonProperty("enemyDropChance")
    public float enemyDropChance = 0.25f;

    /** Maps a weapon's ammoId to the pickup prefab that replenishes it (used by the default drop path). */
    @JsonProperty("ammoPickups")
    public Map<String, String> ammoPickups = new HashMap<>(Map.of(
        "9mm_regular", "assets/entities/prefabs/PICKUP_9mm_std/config.json",
        "energy_cell", "assets/entities/prefabs/PICKUP_energy_std/config.json",
        "napalm_fuel", "assets/entities/prefabs/PICKUP_napalm_std/config.json"
    ));

    /** Chance [0..1] that a player kill drops a health pickup, checked before the ammo drop. */
    @JsonProperty("healthDropChance")
    public float healthDropChance = 0.1f;

    /** Pickup prefab used by the health-drop path. */
    @JsonProperty("healthPickup")
    public String healthPickup = "assets/entities/prefabs/PICKUP_health/config.json";

    // Wave settings
    /** When true, WaveSystem spawns survival waves of enemies around the player. Off by default;
     *  scoring (points/kills) works independently of this. */
    @JsonProperty("waveMode")
    public boolean waveMode = false;

    @JsonProperty("spawnInterval")
    public float spawnInterval = 5.0f;
    
    @JsonProperty("maxEnemiesBase")
    public int maxEnemiesBase = 8;
    
    @JsonProperty("killsPerWave")
    public int killsPerWave = 5;
    
    @JsonProperty("enemyPool")
    public List<String> enemyPool = new ArrayList<>(Arrays.asList("characters/zombie", "characters/zombie_fat"));

    public enum Difficulty {
        EASY, NORMAL, HARD, NIGHTMARE
    }
}
