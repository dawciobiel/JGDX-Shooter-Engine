package pl.shooter.engine.ecs;

import com.badlogic.gdx.graphics.Color;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.world.MapConfig;
import pl.shooter.engine.config.models.PlayerConfig;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.ecs.components.ai.DecisionComponent;
import pl.shooter.engine.logging.EngineLoggers;

import java.util.Map;

/**
 * Factory for creating entities from prefabs and configurations.
 */
public class EntityFactory {
    private static final Logger logger = EngineLoggers.ECS;
    private final EntityManager entityManager;
    private final ConfigService configService;
    private final PrefabService prefabService;
    private final ObjectMapper mapper;
    private final AssetService assetService;

    public EntityFactory(EntityManager entityManager, ConfigService configService, PrefabService prefabService, AssetService assetService) {
        this.entityManager = entityManager;
        this.configService = configService;
        this.prefabService = prefabService;
        this.assetService = assetService;
        this.mapper = JsonService.getMapper();
    }

    public Entity instantiate(EntityRole role, String prefabPath, float x, float y) {
        Entity entity = configService.get(prefabPath);
        if (entity == null) return null;

        // Logic for Player initialization
        if (role == EntityRole.PLAYER) {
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
            pl.shooter.engine.world.MapConfig.LevelSettings.StartingEquipment equipment) {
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

                    // ammoPath is entities/prefabs/AMMUNITION_9mm_regular/config.json
                    String[] parts = ammoPath.split("/");
                    String ammoId = parts[parts.length - 2];
                    inv.addAmmo(ammoId, amount);
                }
            }

            if (equipment.weapons != null) {
                for (String weaponPath : equipment.weapons) {
                    Entity weaponEntity = configService.get(weaponPath);
                    if (weaponEntity != null) {
                        WeaponComponent wc = entityManager.getComponent(weaponEntity, WeaponComponent.class);
                        if (wc != null) {
                            wc.magazineAmmo = wc.magazineSize;
                            // Subtract magazine ammo from inventory to show true reserve
                            if (wc.ammoId != null) {
                                inv.addAmmo(wc.ammoId, -wc.magazineAmmo);
                            }
                            inv.weapons.add(wc);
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
        Entity e = instantiate(EntityRole.PROJECTILE, p, x, y);
        if (e != null) {
            ProjectileComponent pr = entityManager.getComponent(e, ProjectileComponent.class);
            if (pr != null) pr.ownerId = o.getId();
            TransformComponent t = entityManager.getComponent(e, TransformComponent.class);
            if (t != null) t.rotation = a;
            VelocityComponent v = entityManager.getComponent(e, VelocityComponent.class);
            if (v != null) {
                v.vx = (float) Math.cos(Math.toRadians(a)) * v.baseSpeed;
                v.vy = (float) Math.sin(Math.toRadians(a)) * v.baseSpeed;
            }
        }
        return e;
    }

    public void createMuzzleFlash(Entity shooter, float muzzleOffsetX, float muzzleOffsetY) {
        TransformComponent shooterT = entityManager.getComponent(shooter, TransformComponent.class);
        WeaponMountComponent mount = entityManager.getComponent(shooter, WeaponMountComponent.class);
        if (shooterT == null) return;

        float mountX = (mount != null) ? mount.holdX : 0f;
        float mountY = (mount != null) ? mount.holdY : 0f;

        float totalOffsetX = mountX + muzzleOffsetX;
        float totalOffsetY = mountY + muzzleOffsetY;

        double rad = Math.toRadians(shooterT.rotation);
        float rotatedX = (float) (totalOffsetX * Math.cos(rad) - totalOffsetY * Math.sin(rad));
        float rotatedY = (float) (totalOffsetX * Math.sin(rad) + totalOffsetY * Math.cos(rad));

        Entity flash = entityManager.createEntity();
        entityManager.addComponent(flash, new TransformComponent(shooterT.x + rotatedX, shooterT.y + rotatedY));
        entityManager.addComponent(flash, new AttachedToComponent(shooter.getId(), rotatedX, rotatedY));
        
        ParticleComponent pc = new ParticleComponent(0.1f, 0.5f);
        entityManager.addComponent(flash, pc);
        
        ObjectRendererComponent rc = new ObjectRendererComponent(Color.YELLOW, 4f, true);
        entityManager.addComponent(flash, rc);
    }

    public void createDamageIndicator(float x, float y, int damage, Color color) {
        Entity indicator = entityManager.createEntity();
        entityManager.addComponent(indicator, new TransformComponent(x, y));
        // Move upward slowly
        VelocityComponent vc = new VelocityComponent();
        vc.vx = 0f;
        vc.vy = 50f;
        entityManager.addComponent(indicator, vc);
        entityManager.addComponent(indicator, new TextComponent(String.valueOf(damage), color, 1.5f, 0.8f));
    }

    public void createExplosion(float x, float y, Color c) {
        Entity particle = entityManager.createEntity();
        entityManager.addComponent(particle, new TransformComponent(x, y));
        ParticleComponent pc = new ParticleComponent(2.0f, 1.0f);
        entityManager.addComponent(particle, pc);
        ObjectRendererComponent rc = new ObjectRendererComponent(c, 5f, true);
        entityManager.addComponent(particle, rc);
    }

    public void createBloodDecal(float x, float y, Color color, float size, float duration) {
        Entity decal = entityManager.createEntity();
        entityManager.addComponent(decal, new TransformComponent(x, y));
        entityManager.addComponent(decal, new DecalComponent(DecalComponent.Type.BLOOD, duration, color, size));
    }

    public void createBulletHoleDecal(float x, float y) {
        Entity decal = entityManager.createEntity();
        entityManager.addComponent(decal, new TransformComponent(x, y));
        entityManager.addComponent(decal, new DecalComponent(DecalComponent.Type.BULLET_HOLE, 10f, new Color(0.2f, 0.2f, 0.2f, 0.8f), 2f));
    }

    public void createShellEjection(float x, float y, float a) {
    }

    public void createHealthPickup(float x, float y, float a) {
    }

    public void createAmmoBox(String p, int q, float x, float y) {
    }
}
