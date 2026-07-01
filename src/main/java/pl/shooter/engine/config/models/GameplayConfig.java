package pl.shooter.engine.config.models;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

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
    
    @JsonProperty("difficulty")
    public Difficulty difficulty = Difficulty.NORMAL;

    @JsonProperty("friendlyFire")
    public boolean friendlyFire = false;

    @JsonProperty("cleanShotOnly")
    public boolean cleanShotOnly = true;

    @JsonProperty("autoEquipOnPickup")
    public boolean autoEquipOnPickup = true;

    // Wave settings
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
