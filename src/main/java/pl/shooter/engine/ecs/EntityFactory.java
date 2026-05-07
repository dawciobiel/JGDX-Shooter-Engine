package pl.shooter.engine.ecs;

import pl.shooter.engine.logging.EngineLoggers;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.*;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.ecs.systems.DamageSystem;
import pl.shooter.engine.graphics.CharacterRendererFactory;
import pl.shooter.engine.world.MapConfig;

import java.util.Map;
import java.util.Random;
import org.slf4j.Logger;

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

    public Entity instantiate(String prefabId, String role, float x, float y) {
        logger.debug("Instantiating: {} (role: {})", prefabId, role);
        EntityPrefab prefab = prefabService.getPrefab(prefabId, role);
        if (prefab == null) return null;

        Entity entity = entityManager.createEntity();
        for (Map.Entry<String, JsonNode> entry : prefab.components.entrySet()) {
            Class<? extends Component> compClass = prefabService.getComponentClass(entry.getKey());
            if (compClass != null) {
                try {
                    entityManager.addComponent(entity, mapper.treeToValue(entry.getValue(), compClass));
                } catch (Exception e) { e.printStackTrace(); }
            }
        }
        TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
        if (t == null) entityManager.addComponent(entity, new TransformComponent(x, y));
        else { t.x = x; t.y = y; }
        
        postProcessEntity(entity, prefabId, role);
        return entity;
    }

    private void postProcessEntity(Entity entity, String prefabId, String role) {
        CharacterRendererComponent crc = entityManager.getComponent(entity, CharacterRendererComponent.class);
        if (crc != null && crc.renderer == null) crc.renderer = CharacterRendererFactory.create(crc);
        // ... (rest of logic)
    }

    public Entity createPlayer(float x, float y, PlayerConfig playerConfig, MapConfig.LevelSettings.StartingEquipment equipment) {
        Entity entity = instantiate(playerConfig.characterPrefab, "PLAYER", x, y);
        if (entity == null) return null;
        
        InventoryComponent inv = entityManager.getComponent(entity, InventoryComponent.class);
        if (inv == null) {
            inv = new InventoryComponent();
            entityManager.addComponent(entity, inv);
        }
        
        PlayerComponent pc = entityManager.getComponent(entity, PlayerComponent.class);
        System.err.println("[DEBUG] [EntityFactory] PlayerComponent przed dodaniem: " + (pc != null ? "ISTNIEJE" : "NULL"));
        if (pc == null) {
            pc = new PlayerComponent();
            entityManager.addComponent(entity, pc);
            System.err.println("[DEBUG] [EntityFactory] Dodano nowy PlayerComponent.");
        } else {
            System.err.println("[DEBUG] [EntityFactory] PlayerComponent już istniał.");
        }
        
        pc.invincible = playerConfig.invincible;
        pc.infiniteAmmo = playerConfig.infiniteAmmo;
        
        entityManager.addComponent(entity, new NameComponent(playerConfig.nickname));
        
        
        if (equipment != null) {
            System.err.println("[DEBUG] [EntityFactory] equipment: " + equipment);
            
            // 1. First, add all ammo to the inventory
            if (equipment.ammo != null) {
                for (Map.Entry<String, Integer> entry : equipment.ammo.entrySet()) {
                    inv.addAmmo(entry.getKey(), entry.getValue());
                }
            }

            // 2. Then, add weapons so they can auto-pair with existing ammo
            System.err.println("[DEBUG] [EntityFactory] weapons: " + equipment.weapons);
            if (equipment.weapons != null) {
                for (String weaponPrefabPath : equipment.weapons) {
                    // Extract ID (e.g., 'weapons/pistol' -> 'pistol')
                    String weaponId = weaponPrefabPath.contains("/") ? weaponPrefabPath.substring(weaponPrefabPath.lastIndexOf("/") + 1) : weaponPrefabPath;
                    
                    System.err.println("[DEBUG] [EntityFactory] Próbuję wczytać prefab broni: " + weaponId);
                    EntityPrefab weaponPrefab = prefabService.getPrefab(weaponId, "WEAPON");
                    if (weaponPrefab != null && weaponPrefab.components.containsKey("Weapon")) {
                        try {
                            WeaponComponent wc = mapper.treeToValue(weaponPrefab.components.get("Weapon"), WeaponComponent.class);
                            wc.magazineAmmo = wc.magazineSize;
                            inv.addWeapon(wc, prefabService, mapper);
                            entityManager.addComponent(entity, wc); // Force component addition
                        } catch (Exception e) {
                            System.err.println("[DEBUG] [EntityFactory] CRITICAL: Error adding weapon: " + e.getMessage());
                            e.printStackTrace();
                        }
                    } else {
                        System.err.println("[DEBUG] [EntityFactory] Weapon prefab NULL lub brak komponentu 'Weapon' dla: " + weaponPrefabPath);
                    }
                }
            }
        } else {
            System.err.println("[DEBUG] [EntityFactory] equipment IS NULL!");
        }
        return entity;
    }

    // Helper methods
    public Entity createEnemy(String p, float x, float y) { return instantiate(p, "ENEMY", x, y); }
    public Entity createNeutral(String p, float x, float y) { return instantiate(p, "NEUTRAL", x, y); }
    public Entity createObject(String p, float x, float y, boolean push, boolean dest) { return instantiate(p, "OBJECT", x, y); }
    public Entity createProjectile(String p, Entity o, float x, float y, float a) { return instantiate(p, "PROJECTILE", x, y); }
    public void createAmmoBox(String p, int q, float x, float y) { instantiate(p, "AMMUNITION", x, y); }
    public void createExplosion(float x, float y, Color c) { /*...*/ }
    public void createShellEjection(float x, float y, float a) { /*...*/ }
    public void createHealthPickup(float x, float y, float a) { /*...*/ }
}
