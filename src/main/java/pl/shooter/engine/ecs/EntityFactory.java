package pl.shooter.engine.ecs;

import com.badlogic.gdx.graphics.Color;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.loader.ConfigNode;
import pl.shooter.engine.config.models.PlayerConfig;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.graphics.CharacterRendererFactory;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.world.MapConfig;

import java.util.Map;
import java.util.Random;

public class EntityFactory {
    private static final Logger logger = EngineLoggers.ECS;
    private final EntityManager entityManager;
    private final AssetService assetService;
    private final ConfigService configService;
    private final PrefabService prefabService;
    private final ObjectMapper mapper;
    private final Random random = new Random();

    public EntityFactory(EntityManager entityManager, AssetService assetService, ConfigService configService, PrefabService prefabService) {
        this.entityManager = entityManager;
        this.assetService = assetService;
        this.configService = configService;
        this.prefabService = prefabService;
        this.mapper = JsonService.getMapper();
    }

    public EntityManager getEntityManager() {
        return entityManager;
    }

    public Entity instantiate(EntityRole role, String prefabPath, float x, float y) {
        logger.debug("Instantiating: {} (role: {})", prefabPath, role);
        
        ConfigNode node = configService.getConfigLoader().load(prefabPath);
        if (node == null) {
            logger.error("Failed to build entity from prefab path: {}", prefabPath);
            return null;
        }

        Entity entity = entityManager.createEntity();
        
        ConfigNode components = node.getNode("components");
        for (String key : components.asMap().keySet()) {
            Class<? extends Component> compClass = prefabService.getComponentClass(key);
            if (compClass != null) {
                try {
                    entityManager.addComponent(entity, mapper.treeToValue(mapper.valueToTree(components.getNode(key).asMap()), compClass));
                } catch (Exception e) { logger.error("Error adding component: {}", key, e); }
            }
        }
        
        TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
        if (t == null) entityManager.addComponent(entity, new TransformComponent(x, y));
        else { t.x = x; t.y = y; }
        
        postProcessEntity(entity, prefabPath, role.name());
        return entity;
    }

    private void postProcessEntity(Entity entity, String prefabId, String role) {
        RendererComponent rc = entityManager.getComponent(entity, RendererComponent.class);
        if (rc != null && rc.renderer == null) {
            rc.renderer = CharacterRendererFactory.create(rc);
        }
    }

    public Entity createPlayer(float x, float y, String configPath, MapConfig.LevelSettings.StartingEquipment equipment) {
        PlayerConfig playerConfig = configService.get(configPath);
        
        Entity entity = instantiate(EntityRole.PLAYER, playerConfig.characterPrefab, x, y);
        if (entity == null) return null;
        
        InventoryComponent inv = entityManager.getComponent(entity, InventoryComponent.class);
        if (inv == null) {
            inv = new InventoryComponent();
            entityManager.addComponent(entity, inv);
        }
        
        PlayerComponent pc = entityManager.getComponent(entity, PlayerComponent.class);
        if (pc == null) {
            pc = new PlayerComponent();
            entityManager.addComponent(entity, pc);
        }
        
        pc.invincible = playerConfig.invincible;
        pc.infiniteAmmo = playerConfig.infiniteAmmo;
        
        entityManager.addComponent(entity, new NameComponent(playerConfig.nickname));
        
        if (equipment != null) {
            if (equipment.ammo != null) {
                for (Map.Entry<String, Integer> entry : equipment.ammo.entrySet()) {
                    inv.addAmmo(entry.getKey(), entry.getValue());
                }
            }

            if (equipment.weapons != null) {
                for (String weaponPath : equipment.weapons) {
                    ConfigNode weaponNode = configService.getConfigLoader().load(weaponPath);
                    if (weaponNode != null && weaponNode.has("components")) {
                        JsonNode weaponComp = mapper.valueToTree(weaponNode.getNode("components").asMap().get("Weapon"));
                        try {
                            WeaponComponent wc = mapper.treeToValue(weaponComp, WeaponComponent.class);
                            wc.magazineAmmo = wc.magazineSize;
                            inv.addWeapon(wc, prefabService, mapper);
                            entityManager.addComponent(entity, wc);
                        } catch (Exception e) {
                            logger.error("Error adding weapon: {}", e.getMessage(), e);
                        }
                    }
                }
            }
        }
        return entity;
    }

    public Entity createEnemy(EntityRole role, String p, float x, float y) { return instantiate(role, p, x, y); }
    public Entity createNeutral(EntityRole role, String p, float x, float y) { return instantiate(role, p, x, y); }
    public Entity createObject(EntityRole role, String p, float x, float y) { return instantiate(role, p, x, y); }
    public Entity createProjectile(String p, Entity o, float x, float y, float a) { return instantiate(EntityRole.PROJECTILE, p, x, y); }
    public void createAmmoBox(String p, int q, float x, float y) { instantiate(EntityRole.AMMUNITION, p, x, y); }
    
    public void createExplosion(float x, float y, Color c) { /*...*/ }
    public void createShellEjection(float x, float y, float a) { /*...*/ }
    public void createHealthPickup(float x, float y, float a) { /*...*/ }
}
