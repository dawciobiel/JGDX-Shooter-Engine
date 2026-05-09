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
        pc.characterPrefab = node.getString("characterPrefab", "entities/characters/template/player/data/config.json");
        pc.initialScore = node.getInt("initialScore", 0);
        pc.invincible = node.getBoolean("invincible", false);
        pc.infiniteAmmo = node.getBoolean("infiniteAmmo", false);
        return pc;
    }

    @Override
    public String type() {
        return EntityRole.PLAYER.name();
    }
}
