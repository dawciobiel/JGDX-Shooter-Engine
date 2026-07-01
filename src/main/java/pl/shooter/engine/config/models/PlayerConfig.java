package pl.shooter.engine.config.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Defines the player's specific configuration.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class PlayerConfig {
    public String nickname = "Unknown Player";
    public String type = "PLAYER";
    
    public float initialScore = 0;
    public boolean invincible = false;
    public boolean infiniteAmmo = false;
    
    public AudioConfig audio = new AudioConfig();
    
    public static class AudioConfig {
        public float masterVolume = 1.0f;
        public float sfxVolume = 0.3f;
        public float musicVolume = 0.5f;
    }
}
