package pl.shooter.engine.ecs;

import java.util.Map;

import org.slf4j.Logger;

import com.badlogic.gdx.graphics.Color;
import com.fasterxml.jackson.databind.ObjectMapper;

import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.EntityPrefab;
import pl.shooter.engine.config.models.PlayerConfig;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.AttachedToComponent;
import pl.shooter.engine.ecs.components.ColliderComponent;
import pl.shooter.engine.ecs.components.DecalComponent;
import pl.shooter.engine.ecs.components.InventoryComponent;
import pl.shooter.engine.ecs.components.NameComponent;
import pl.shooter.engine.ecs.components.ObjectRendererComponent;
import pl.shooter.engine.ecs.components.ParticleComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.PlayerStatsComponent;
import pl.shooter.engine.ecs.components.ScoreComponent;
import pl.shooter.engine.ecs.components.ProjectileComponent;
import pl.shooter.engine.ecs.components.TextComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.ecs.components.WeaponMountComponent;
import pl.shooter.engine.logging.EngineLoggers;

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

    public EntityManager getEntityManager() {
        return entityManager;
    }

    public Entity instantiate(EntityRole role, String prefabPath, float x, float y) {
        return instantiate(role, prefabPath, x, y, null);
    }

    /**
     * Instantiates a prefab with per-instance component overrides applied on top of it.
     *
     * @param componentOverrides component alias &rarr; field values (e.g. parsed from a Tiled
     *        object's {@code comp.*} properties); {@code null} or empty means "prefab as-is"
     */
    public Entity instantiate(EntityRole role, String prefabPath, float x, float y, Map<String, Object> componentOverrides) {
        Entity entity = configService.get(prefabPath, componentOverrides);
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

        // Record the source prefab on standalone weapon entities (ground weapons)
        // so they can be re-created when dropped/picked up again. Skip living units
        // (players/AI), whose weapon comes from a composed prefab.
        WeaponComponent weapon = entityManager.getComponent(entity, WeaponComponent.class);
        if (weapon != null && weapon.sourcePrefab == null
                && !entityManager.hasComponent(entity, PlayerComponent.class)
                && !entityManager.hasComponent(entity, AIComponent.class)) {
            weapon.sourcePrefab = prefabPath;
        }

        return entity;
    }

    public Entity createPlayer(float x, float y, String configPath, String characterPrefab,
            pl.shooter.engine.world.MapConfig.LevelSettings.StartingEquipment equipment) {
        return createPlayer(x, y, configPath, characterPrefab, equipment, null);
    }

    /** @see #instantiate(EntityRole, String, float, float, Map) for {@code componentOverrides}. */
    public Entity createPlayer(float x, float y, String configPath, String characterPrefab,
            pl.shooter.engine.world.MapConfig.LevelSettings.StartingEquipment equipment,
            Map<String, Object> componentOverrides) {
        PlayerConfig playerConfig = configService.loadAssetConfig(configPath, PlayerConfig.class);

        Entity entity = instantiate(EntityRole.PLAYER, characterPrefab, x, y, componentOverrides);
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

        if (entityManager.getComponent(entity, PlayerStatsComponent.class) == null) {
            entityManager.addComponent(entity, new PlayerStatsComponent());
        }

        // Score/kills tracking (drives the HUD SCORE panel). The wave counter stays at its
        // default until wave mode is enabled (see GameplayConfig.waveMode).
        if (entityManager.getComponent(entity, ScoreComponent.class) == null) {
            entityManager.addComponent(entity, new ScoreComponent());
        }

        entityManager.addComponent(entity, new NameComponent(playerConfig.nickname));

        if (equipment != null) {
            if (equipment.ammo != null) {
                for (Map.Entry<String, Integer> entry : equipment.ammo.entrySet()) {
                    String ammoPath = entry.getKey();
                    int amount = entry.getValue();

                    String ammoId = resolveAmmoId(ammoPath);
                    inv.addAmmo(ammoId, amount);
                    logger.trace("Added {} rounds of ammo (ID: {}) to player inventory from {}", amount, ammoId, ammoPath);
                }
            }

            if (equipment.weapons != null) {
                for (String weaponPath : equipment.weapons) {
                    Entity weaponEntity = configService.get(weaponPath);
                    if (weaponEntity != null) {
                        WeaponComponent wc = entityManager.getComponent(weaponEntity, WeaponComponent.class);
                        if (wc != null) {
                            if (wc.sourcePrefab == null) wc.sourcePrefab = weaponPath;
                            wc.magazineAmmo = wc.magazineSize;
                            // Subtract magazine ammo from inventory to show true reserve
                            if (wc.ammoId != null) {
                                inv.addAmmo(wc.ammoId, -wc.magazineAmmo);
                                logger.trace("Subtracted {} rounds from {} reserve for initial magazine", wc.magazineAmmo, wc.ammoId);
                            } else {
                                logger.warn("Weapon {} has no ammoId defined! Reloading will not work.", wc.id);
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

    /**
     * Resolves the ammoId for a given pickup prefab path.
     * Tries to load the prefab and read its AmmoPickup component.
     */
    private String resolveAmmoId(String ammoPath) {
        try {
            EntityPrefab prefab = configService.loadAssetConfig(ammoPath, EntityPrefab.class);
            if (prefab != null && prefab.components != null) {
                Object ammoComp = prefab.components.get("AmmoPickup");
                if (ammoComp instanceof Map) {
                    Object id = ((Map<?, ?>) ammoComp).get("ammoId");
                    if (id != null) return id.toString();
                }
            }
        } catch (Exception e) {
            logger.warn("Failed to resolve ammoId for {}: {}. Falling back to folder name.", ammoPath, e.getMessage());
        }
        
        // Fallback: use the folder name as the ID (legacy behavior)
        String[] parts = ammoPath.split("/");
        if (parts.length >= 2) {
            return parts[parts.length - 2];
        }
        return ammoPath;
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

    public Entity createProjectile(String p, Entity o, float x, float y, float a, int category) {
        Entity e = instantiate(EntityRole.PROJECTILE, p, x, y);
        if (e != null) {
            ProjectileComponent pr = entityManager.getComponent(e, ProjectileComponent.class);
            if (pr != null) {
                pr.ownerId = o.getId();
                // Get weapon ID from shooter's active weapon
                WeaponComponent weapon = entityManager.getComponent(o, WeaponComponent.class);
                if (weapon != null) {
                    pr.weaponId = weapon.id;
                }
            }
            
            ColliderComponent collider = entityManager.getComponent(e, ColliderComponent.class);
            if (collider != null && collider.dynamic) {
                collider.category = category;
                // Set mask: Player projectiles hit Enemies+Walls, Enemy projectiles hit Player+Walls
                boolean isPlayer = (category == CollisionLayers.PLAYER_PROJ);
                collider.mask = isPlayer ? (CollisionLayers.WALL | CollisionLayers.ENEMY) : (CollisionLayers.WALL | CollisionLayers.PLAYER);
            }
            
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

        float worldMuzzleX = shooterT.x + rotatedX;
        float worldMuzzleY = shooterT.y + rotatedY;

        // 1. Central Muzzle Glow (Attached to gun)
        Entity flash = entityManager.createEntity();
        entityManager.addComponent(flash, new TransformComponent(worldMuzzleX, worldMuzzleY));
        entityManager.addComponent(flash, new AttachedToComponent(shooter.getId(), rotatedX, rotatedY));
        
        // Fast fade: alpha 1.0 -> 0 in 0.1s => fadeSpeed = 10
        // Shrink: radius 12 -> 0 in 0.1s => scaleSpeed = 120
        ParticleComponent pc = new ParticleComponent(10.0f, 120.0f);
        entityManager.addComponent(flash, pc);
        
        ObjectRendererComponent rc = new ObjectRendererComponent(new Color(1f, 0.9f, 0.4f, 1f), 12f, true);
        entityManager.addComponent(flash, rc);

        // 2. Randomized Sparks (World space)
        int sparkCount = com.badlogic.gdx.math.MathUtils.random(2, 7);
        for (int i = 0; i < sparkCount; i++) {
            Entity spark = entityManager.createEntity();
            entityManager.addComponent(spark, new TransformComponent(worldMuzzleX, worldMuzzleY));
            
            // Random direction in a 40-degree cone ahead of the gun
            float sparkAngle = shooterT.rotation + com.badlogic.gdx.math.MathUtils.random(-20f, 20f);
            float speed = com.badlogic.gdx.math.MathUtils.random(100f, 300f);
            
            VelocityComponent vc = new VelocityComponent();
            vc.vx = (float) Math.cos(Math.toRadians(sparkAngle)) * speed;
            vc.vy = (float) Math.sin(Math.toRadians(sparkAngle)) * speed;
            entityManager.addComponent(spark, vc);
            
            // Lifetime: 0.1s to 0.5s
            float lifetime = com.badlogic.gdx.math.MathUtils.random(0.1f, 0.5f);
            float fadeSpeed = 1.0f / lifetime;
            
            ParticleComponent spc = new ParticleComponent(fadeSpeed, 0f);
            entityManager.addComponent(spark, spc);
            
            // Copy the shared Color constant — ParticleUpdateSystem fades the component's
            // color alpha in place, which would otherwise permanently mutate Color.YELLOW/ORANGE
            // (making every later use, e.g. yellow damage numbers, render fully transparent).
            Color sparkColor = com.badlogic.gdx.math.MathUtils.randomBoolean() ? Color.YELLOW : Color.ORANGE;
            entityManager.addComponent(spark, new ObjectRendererComponent(new Color(sparkColor), 2f, true));
        }
    }

    public void createDamageIndicator(float x, float y, int damage, Color color) {
        Entity indicator = entityManager.createEntity();
        entityManager.addComponent(indicator, new TransformComponent(x, y));
        // Move upward slowly
        VelocityComponent vc = new VelocityComponent();
        vc.vx = 0f;
        vc.vy = 50f;
        entityManager.addComponent(indicator, vc);
        // Copy the colour so the indicator never shares a global Color constant (defensive).
        entityManager.addComponent(indicator, new TextComponent(String.valueOf(damage), new Color(color), 1.5f, 0.8f));
    }

    /** Floating "+score" popup shown on a kill (see GameplayConfig.showScorePopup). */
    public void createScorePopup(float x, float y, int score, Color color) {
        Entity popup = entityManager.createEntity();
        entityManager.addComponent(popup, new TransformComponent(x, y + 20f));
        VelocityComponent vc = new VelocityComponent();
        vc.vx = 0f;
        vc.vy = 60f;
        entityManager.addComponent(popup, vc);
        // Copy the colour (defensive — never retain a shared Color constant).
        entityManager.addComponent(popup, new TextComponent("+" + score, new Color(color), 1.6f, 1.0f));
    }

    public void createExplosion(float x, float y, Color c) {
        Entity particle = entityManager.createEntity();
        entityManager.addComponent(particle, new TransformComponent(x, y));
        ParticleComponent pc = new ParticleComponent(1.5f, 0.5f); // Slower fade
        entityManager.addComponent(particle, pc);
        ObjectRendererComponent rc = new ObjectRendererComponent(new Color(c), 8f, true); // Larger
        entityManager.addComponent(particle, rc);
    }

    public void createSpark(float x, float y) {
        Entity spark = entityManager.createEntity();
        entityManager.addComponent(spark, new TransformComponent(x, y));
        ParticleComponent pc = new ParticleComponent(10.0f, 20.0f); // Very fast fade and shrink
        entityManager.addComponent(spark, pc);
        ObjectRendererComponent rc = new ObjectRendererComponent(new Color(1f, 1f, 0.8f, 0.5f), 3f, true);
        entityManager.addComponent(spark, rc);
    }

    public void createBloodDecal(float x, float y, Color color, float size, float duration) {
        Entity decal = entityManager.createEntity();
        entityManager.addComponent(decal, new TransformComponent(x, y));
        // Use a NEW color instance to prevent mutating shared template colors
        entityManager.addComponent(decal, new DecalComponent(DecalComponent.Type.BLOOD, duration, new Color(color), size));
    }

    public void createBulletHoleDecal(float x, float y) {
        Entity decal = entityManager.createEntity();
        entityManager.addComponent(decal, new TransformComponent(x, y));
        entityManager.addComponent(decal, new DecalComponent(DecalComponent.Type.BULLET_HOLE, 10f, new Color(0.1f, 0.1f, 0.1f, 0.6f), 1.5f));
    }
}
