package pl.shooter.engine.config.loader;

import pl.shooter.engine.config.models.PlayerConfig;
import pl.shooter.engine.ecs.EntityRole;

/**
 * Builds PlayerConfig from ConfigNode.
 */
public class PlayerBuilder implements EntityBuilder<PlayerConfig> {
    @Override
    public PlayerConfig build(ConfigNode node, AssetLoader assets) {
        PlayerConfig pc = new PlayerConfig();
        pc.nickname = node.getString("nickname", "Unknown Player");
        pc.initialScore = node.getInt("initialScore", 0);
        pc.invincible = node.getBoolean("invincible", false);
        pc.infiniteAmmo = node.getBoolean("infiniteAmmo", false);
        
        // Load audio configuration
        ConfigNode audioNode = node.getNode("audio");
        if (audioNode != null) {
            pc.audio.masterVolume = audioNode.getFloat("masterVolume", 1.0f);
            pc.audio.sfxVolume = audioNode.getFloat("sfxVolume", 0.3f);
            pc.audio.musicVolume = audioNode.getFloat("musicVolume", 0.5f);
        }
        
        return pc;
    }

    @Override
    public String type() {
        return EntityRole.PLAYER.name();
    }
}
