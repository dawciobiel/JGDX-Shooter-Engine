package pl.shooter.engine.ecs;

import com.badlogic.gdx.graphics.Color;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigMapper;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.EntityPrefab;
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
    private final ConfigMapper mapper;
    private final Random random = new Random();

    public EntityFactory(EntityManager entityManager, AssetService assetService, ConfigService configService, PrefabService prefabService) {
        this.entityManager = entityManager;
        this.assetService = assetService;
        this.configService = configService;
        this.prefabService = prefabService;
        this.mapper = new ConfigMapper(JsonService.getMapper());
    }

    public EntityManager getEntityManager() {
        return entityManager;
    }

    public Entity instantiate(EntityRole role, String prefabPath, float x, float y) {
        logger.debug("Instantiating: {} (role: {})", prefabPath, role);

        Entity entity = configService.get(prefabPath);
        if (entity == null) {
            logger.error("Failed to build entity from prefab path: {}", prefabPath);
            return null;
        }

        TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
        if (t == null) {
            entityManager.addComponent(entity, new TransformComponent(x, y));
        } else {
            t.x = x;
            t.y = y;
        }
        
        return entity;
    }

    public Entity createPlayer(float x, float y, String configPath, String characterPrefab, MapConfig.LevelSettings.StartingEquipment equipment) {
        PlayerConfig playerConfig = configService.loadAssetConfig(configPath, PlayerConfig.class);
        
        // Use characterPrefab passed from map config
        Entity entity = instantiate(EntityRole.PLAYER, characterPrefab, x, y);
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
                    String ammoPath = entry.getKey();
                    int amount = entry.getValue();
                    
                    // Load ammo prefab to get AmmoComponent
                    EntityPrefab ammoPrefab = prefabService.getPrefab(ammoPath, "AMMUNITION");
                    if (ammoPrefab != null && ammoPrefab.components.containsKey("Ammo")) {
                        AmmoComponent ac = mapper.map(ammoPrefab.components.get("Ammo"), AmmoComponent.class);
                        if (ac != null) {
                            ac.configPath = ammoPath; // Ensure path is set
                            inv.addAmmo(ac.id, amount); // Add using ID from prefab
                            inv.ammo.add(ac);
                        }
                    }
                }
            }

            if (equipment.weapons != null) {
                for (String weaponPath : equipment.weapons) {
                    Entity weaponEntity = configService.get(weaponPath); 
                    if (weaponEntity != null) {
                        WeaponComponent wc = entityManager.getComponent(weaponEntity, WeaponComponent.class);
                        if (wc != null) {
                            wc.magazineAmmo = wc.magazineSize;
                            inv.addWeapon(wc, prefabService, mapper);
                            entityManager.addComponent(entity, wc);
                        }
                        // Weapon entity is just used as a template, it shouldn't exist in the world
                        entityManager.removeEntity(weaponEntity);
                    }
                }
            }
        }
        return entity;
    }

    public Entity createEnemy(EntityRole role, String p, float x, float y) { return instantiate(role, p, x, y); }
    public Entity createNeutral(EntityRole role, String p, float x, float y) { return instantiate(role, p, x, y); }
    public Entity createObject(EntityRole role, String p, float x, float y) { return instantiate(role, p, x, y); }
    public Entity createProjectile(String p, Entity o, float x, float y, float a) {
        Entity entity = instantiate(EntityRole.PROJECTILE, p, x, y);
        if (entity != null) {
            TransformComponent tc = entityManager.getComponent(entity, TransformComponent.class);
            if (tc != null) tc.rotation = a;
            
            VelocityComponent vc = entityManager.getComponent(entity, VelocityComponent.class);
            if (vc != null) {
                vc.vx = com.badlogic.gdx.math.MathUtils.cosDeg(a) * vc.baseSpeed;
                vc.vy = com.badlogic.gdx.math.MathUtils.sinDeg(a) * vc.baseSpeed;
            }
            
            ProjectileComponent pc = entityManager.getComponent(entity, ProjectileComponent.class);
            if (pc != null) pc.ownerId = o.getId();
        }
        return entity;
    }
    public void createAmmoBox(String p, int q, float x, float y) { instantiate(EntityRole.AMMUNITION, p, x, y); }
    
    public void createExplosion(float x, float y, Color c) { /*...*/ }
    public void createShellEjection(float x, float y, float a) { /*...*/ }
    public void createHealthPickup(float x, float y, float a) { /*...*/ }
}
