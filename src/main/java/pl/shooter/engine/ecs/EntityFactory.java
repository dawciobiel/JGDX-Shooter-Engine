package pl.shooter.engine.ecs;

import com.badlogic.gdx.graphics.Color;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigMapper;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.EntityPrefab;
import pl.shooter.engine.config.models.PlayerConfig;
import pl.shooter.engine.ecs.components.*;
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

    public EntityFactory(EntityManager entityManager, AssetService assetService, ConfigService configService,
            PrefabService prefabService) {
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
        Entity entity = configService.get(prefabPath);
        if (entity == null) {
            logger.error("Failed to build entity from prefab path: {}", prefabPath);
            return null;
        }

        // Add metadata for Save/Load
        entityManager.addComponent(entity, new MetadataComponent(role, prefabPath));

        // Force Inventory and default weapon for enemies to ensure CombatSystem
        // processes them
        if (role == EntityRole.ENEMY) {
            InventoryComponent inv = entityManager.getComponent(entity, InventoryComponent.class);
            if (inv == null) {
                inv = new InventoryComponent();
                entityManager.addComponent(entity, inv);
            }

            if (inv.weapons.isEmpty()) {
                Entity weaponEntity = configService.get("entities/prefabs/WEAPON_projectile_glock/config.json");
                if (weaponEntity != null) {
                    WeaponComponent wc = entityManager.getComponent(weaponEntity, WeaponComponent.class);
                    if (wc != null) {
                        wc.lastShotTime = -wc.fireRate;
                        wc.autoReload = true; // Force auto-reload for enemies
                        inv.addWeapon(wc, prefabService, mapper);
                        entityManager.addComponent(entity, wc);
                    }
                    entityManager.removeEntity(weaponEntity);
                }
            } else {
                // Ensure existing weapons are configured
                for (WeaponComponent wc : inv.weapons) {
                    wc.lastShotTime = -wc.fireRate;
                    wc.autoReload = true; // Force auto-reload for enemies
                }
            }
            
            // Initialize ammo counts and components
            if (inv.startingAmmo != null) {
                for (Map.Entry<String, Integer> entry : inv.startingAmmo.entrySet()) {
                    String ammoId = entry.getKey();
                    int amount = entry.getValue();
                    inv.addAmmo(ammoId, amount);

                    // Load AmmoComponent
                    String ammoPath = "entities/prefabs/AMMUNITION_" + ammoId + "/config.json";
                    EntityPrefab ammoPrefab = prefabService.getPrefab(ammoPath, "AMMUNITION");
                    if (ammoPrefab != null && ammoPrefab.components.containsKey("Ammo")) {
                        try {
                            AmmoComponent ac = mapper.map(ammoPrefab.components.get("Ammo"), AmmoComponent.class);
                            ac.configPath = ammoPath;
                            ac.id = ammoId;
                            inv.ammo.add(ac);
                        } catch (Exception e) {
                            EngineLoggers.ECS.error("Failed to map ammo: {}", e.getMessage());
                        }
                    }
                }
            }
        } else if (role == EntityRole.PLAYER) {
            PlayerComponent pc = entityManager.getComponent(entity, PlayerComponent.class);
            VelocityComponent vc = entityManager.getComponent(entity, VelocityComponent.class);
            if (pc != null && vc != null) {
                pc.speed = vc.baseSpeed;
            }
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

    public Entity createPlayer(float x, float y, String configPath, String characterPrefab,
            MapConfig.LevelSettings.StartingEquipment equipment) {
        PlayerConfig playerConfig = configService.loadAssetConfig(configPath, PlayerConfig.class);

        Entity entity = instantiate(EntityRole.PLAYER, characterPrefab, x, y);
        if (entity == null)
            return null;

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

                    EntityPrefab ammoPrefab = prefabService.getPrefab(ammoPath, "AMMUNITION");
                    if (ammoPrefab != null && ammoPrefab.components.containsKey("Ammo")) {
                        AmmoComponent ac = mapper.map(ammoPrefab.components.get("Ammo"), AmmoComponent.class);
                        if (ac != null) {
                            ac.configPath = ammoPath;
                            inv.addAmmo(ac.id, amount);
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
                        entityManager.removeEntity(weaponEntity);
                    }
                }
            }
        }
        return entity;
    }

    public Entity createEnemy(EntityRole role, String p, float x, float y) {
        return instantiate(role, p, x, y);
    }

    public Entity createNeutral(EntityRole role, String p, float x, float y) {
        return instantiate(role, p, x, y);
    }

    public Entity createObject(EntityRole role, String p, float x, float y) {
        return instantiate(role, p, x, y);
    }

    public Entity createProjectile(String p, Entity o, float x, float y, float a) {
        Entity entity = instantiate(EntityRole.PROJECTILE, p, x, y);
        if (entity != null) {
            TransformComponent tc = entityManager.getComponent(entity, TransformComponent.class);
            if (tc != null)
                tc.rotation = a;

            VelocityComponent vc = entityManager.getComponent(entity, VelocityComponent.class);
            if (vc != null) {
                vc.vx = com.badlogic.gdx.math.MathUtils.cosDeg(a) * vc.baseSpeed;
                vc.vy = com.badlogic.gdx.math.MathUtils.sinDeg(a) * vc.baseSpeed;
            }

            ProjectileComponent pc = entityManager.getComponent(entity, ProjectileComponent.class);
            if (pc != null) {
                pc.ownerId = o.getId();
                
                // Apply damage multiplier from the owner if available
                AttackComponent attack = entityManager.getComponent(o, AttackComponent.class);
                if (attack != null) {
                    pc.damage *= attack.damageMultiplier;
                }
            }
        }
        return entity;
    }

    public void createAmmoBox(String p, int q, float x, float y) {
        instantiate(EntityRole.AMMUNITION, p, x, y);
    }

    public void createMuzzleFlash(Entity shooter, float muzzleOffsetX, float muzzleOffsetY) {
        TransformComponent shooterT = entityManager.getComponent(shooter, TransformComponent.class);
        WeaponMountComponent mount = entityManager.getComponent(shooter, WeaponMountComponent.class);
        if (shooterT == null) return;

        float mountX = (mount != null) ? mount.holdX : 0f;
        float mountY = (mount != null) ? mount.holdY : 0f;

        // Total offset relative to shooter center
        float totalOffsetX = mountX + muzzleOffsetX;
        float totalOffsetY = mountY + muzzleOffsetY;

        // Rotate the offset by the shooter's current rotation
        double rad = Math.toRadians(shooterT.rotation);
        float rotatedX = (float) (totalOffsetX * Math.cos(rad) - totalOffsetY * Math.sin(rad));
        float rotatedY = (float) (totalOffsetX * Math.sin(rad) + totalOffsetY * Math.cos(rad));

        float finalX = shooterT.x + rotatedX;
        float finalY = shooterT.y + rotatedY;

        Entity flash = entityManager.createEntity();
        entityManager.addComponent(flash, new TransformComponent(finalX, finalY));
        entityManager.addComponent(flash, new AttachedToComponent(shooter.getId(), rotatedX, rotatedY));
        
        // Small, fast-fading particle
        ParticleComponent pc = new ParticleComponent(0.1f, 0.5f);
        entityManager.addComponent(flash, pc);
        
        ObjectRendererComponent rc = new ObjectRendererComponent(Color.YELLOW, 4f, true);
        entityManager.addComponent(flash, rc);
    }

    public void createExplosion(float x, float y, Color c) {
        Entity particle = entityManager.createEntity();
        entityManager.addComponent(particle, new TransformComponent(x, y));
        
        // Lower values mean slower fading/shrinking, keeping the effect visible longer
        ParticleComponent pc = new ParticleComponent(2.0f, 1.0f);
        entityManager.addComponent(particle, pc);
        
        ObjectRendererComponent rc = new ObjectRendererComponent(c, 5f, true);
        entityManager.addComponent(particle, rc);
    }

    public void createBloodDecal(float x, float y, Color color, float size, float duration) {
        Entity decal = entityManager.createEntity();
        entityManager.addComponent(decal, new TransformComponent(x, y));
        
        // Decal jako encja z czasem życia obsługiwana przez DecalSystem
        entityManager.addComponent(decal, new DecalComponent(DecalComponent.Type.BLOOD, duration, color, size));
    }

    public void createBulletHoleDecal(float x, float y) {
        Entity decal = entityManager.createEntity();
        entityManager.addComponent(decal, new TransformComponent(x, y));
        
        // Czarny ślad po pocisku, czas życia 10s
        entityManager.addComponent(decal, new DecalComponent(DecalComponent.Type.BULLET_HOLE, 10.0f, Color.BLACK, 5f));
    }

    public void createShellEjection(float x, float y, float a) {
        // TODO: Implement visual effect
    }

    public void createHealthPickup(float x, float y, float a) {
        // TODO: Implement health pickup
    }
}
