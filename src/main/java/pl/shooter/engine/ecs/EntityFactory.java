package pl.shooter.engine.ecs;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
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

/**
 * Modern Entity Factory.
 * Assembles entities based on provided prefabs or data-driven templates.
 */
public class EntityFactory {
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

    /**
     * Instantiates an entity from a prefab.
     * @param prefabId Path to the prefab.
     * @param x Initial X position.
     * @param y Initial Y position.
     * @return The created entity.
     */
    public Entity instantiate(String prefabId, String role, float x, float y) {
        System.out.println("[EntityFactory] Instantiating: " + prefabId + " (role: " + role + ") at " + x + "," + y);
        EntityPrefab prefab = prefabService.getPrefab(prefabId, role);
        if (prefab == null) {
            System.err.println("[EntityFactory] Prefab NOT FOUND: " + prefabId);
            return null;
        }

        Entity entity = entityManager.createEntity();
        System.out.println("[EntityFactory] Created entity ID: " + entity.getId());
        
        for (Map.Entry<String, JsonNode> entry : prefab.components.entrySet()) {
            String alias = entry.getKey();
            JsonNode componentData = entry.getValue();
            
            Class<? extends Component> componentClass = prefabService.getComponentClass(alias);
            if (componentClass != null) {
                try {
                    Component component = mapper.treeToValue(componentData, componentClass);
                    entityManager.addComponent(entity, component);
                    System.out.println("[EntityFactory] Added component: " + alias);
                } catch (Exception e) {
                    System.err.println("[EntityFactory] Error deserializing component '" + alias + "': " + e.getMessage());
                }
            } else {
                System.err.println("[EntityFactory] Unknown component alias: " + alias);
            }
        }

        // Always ensure Transform exists and is set to provided coordinates
        TransformComponent transform = entityManager.getComponent(entity, TransformComponent.class);
        if (transform == null) {
            transform = new TransformComponent(x, y);
            entityManager.addComponent(entity, transform);
        } else {
            transform.x = x;
            transform.y = y;
        }

        postProcessEntity(entity, prefabId);
        return entity;
    }

    private void postProcessEntity(Entity entity, String prefabId) {
        System.out.println("[EntityFactory] Post-processing entity ID: " + entity.getId());
        // ... (rest of method)
        CharacterRendererComponent crc = entityManager.getComponent(entity, CharacterRendererComponent.class);
        if (crc != null && crc.renderer == null) {
            crc.renderer = CharacterRendererFactory.create(crc);
        }

        // Handle Animation initialization
        AnimationComponent anim = entityManager.getComponent(entity, AnimationComponent.class);
        if (anim != null && (anim.animations == null || anim.animations.isEmpty()) && anim.config != null) {
            for (Map.Entry<AnimationComponent.State, AnimationComponent.AnimationData> entry : anim.config.entrySet()) {
                AnimationComponent.AnimationData data = entry.getValue();
                Animation<TextureRegion> animation = null;

                String resolvedPath = assetService.resolveEntityAsset(prefabId, data.path, "sprites");
                if (resolvedPath != null) {
                    if ("SHEET".equals(data.type)) {
                        Texture sheet = assetService.getTexture(resolvedPath);
                        if (sheet != null) {
                            TextureRegion[][] tmp = TextureRegion.split(sheet, sheet.getWidth() / data.cols, sheet.getHeight() / data.rows);
                            TextureRegion[] frames = new TextureRegion[data.count > 0 ? data.count : data.cols * data.rows];
                            int index = 0;
                            for (int i = 0; i < data.rows; i++) {
                                for (int j = 0; j < data.cols; j++) {
                                    if (index < frames.length) frames[index++] = tmp[i][j];
                                }
                            }
                            animation = new Animation<>(data.frameDuration, frames);
                        }
                    } else if ("FILES".equals(data.type)) {
                        Array<TextureRegion> frames = new Array<>();
                        for (int i = 0; i < data.count; i++) {
                            String framePath = assetService.resolveEntityAsset(prefabId, data.path + "_" + i + ".png", "sprites");
                            if (framePath != null) {
                                Texture tex = assetService.getTexture(framePath);
                                if (tex != null) frames.add(new TextureRegion(tex));
                            }
                        }
                        if (frames.size > 0) animation = new Animation<>(data.frameDuration, frames);
                    }
                }

                if (animation != null) {
                    anim.animations.put(entry.getKey(), animation);
                }
            }
        }

        // Handle Static Texture initialization
        TextureComponent tex = entityManager.getComponent(entity, TextureComponent.class);
        if (tex != null && tex.assetPath != null && !tex.assetPath.isEmpty()) {
            String resolved = assetService.resolveEntityAsset(prefabId, tex.assetPath, "sprites");
            if (resolved != null) {
                tex.assetPath = resolved; 
            }
        }

        // Handle Sound initialization
        SoundComponent sound = entityManager.getComponent(entity, SoundComponent.class);
        if (sound != null) {
            for (Map.Entry<SoundComponent.Action, String> entry : sound.soundPaths.entrySet()) {
                String resolved = assetService.resolveEntityAsset(prefabId, entry.getValue(), "audio");
                if (resolved != null) {
                    entry.setValue(resolved);
                }
            }
        }

        // Handle Weapon initialization
        WeaponComponent weapon = entityManager.getComponent(entity, WeaponComponent.class);
        if (weapon != null) {
            weapon.magazineAmmo = weapon.magazineSize;
            
            // Resolve weapon icon
            if (weapon.iconPath != null) {
                String resolvedIcon = assetService.resolveUIAsset("icons/" + weapon.iconPath);
                if (resolvedIcon != null) weapon.iconPath = resolvedIcon;
            }
            
            // Resolve weapon sounds
            if (weapon.shootSound != null) {
                String resolved = assetService.resolveEntityAsset(prefabId, weapon.shootSound, "audio");
                if (resolved != null) weapon.shootSound = resolved;
            }
            if (weapon.reloadSound != null) {
                String resolved = assetService.resolveEntityAsset(prefabId, weapon.reloadSound, "audio");
                if (resolved != null) weapon.reloadSound = resolved;
            }
            if (weapon.emptySound != null) {
                String resolved = assetService.resolveEntityAsset(prefabId, weapon.emptySound, "audio");
                if (resolved != null) weapon.emptySound = resolved;
            }
        }

        // Handle Steering initialization
        SteeringComponent steering = entityManager.getComponent(entity, SteeringComponent.class);
        if (steering != null) {
            steering.transform = entityManager.getComponent(entity, TransformComponent.class);
            steering.velocity = entityManager.getComponent(entity, VelocityComponent.class);
        }
    }

    public void setCurrentMapFolder(String folder) {}

    // --- CHARACTER CREATION ---
public Entity createPlayer(float x, float y, PlayerConfig playerConfig, MapConfig.LevelSettings.StartingEquipment equipment) {
    System.out.println("[EntityFactory] createPlayer called.");
    if (equipment != null) {
        System.out.println("[EntityFactory] Starting equipment is NOT null.");
        if (equipment.weapons != null) System.out.println("[EntityFactory] Weapons: " + equipment.weapons.size());
        else System.out.println("[EntityFactory] Weapons is null.");

        if (equipment.ammo != null) System.out.println("[EntityFactory] Ammo keys: " + equipment.ammo.keySet());
        else System.out.println("[EntityFactory] Ammo is null.");
    } else {
        System.out.println("[EntityFactory] Starting equipment IS NULL.");
    }

    Entity entity = instantiate(playerConfig.characterPrefab, x, y);
    // ... rest of method
        PlayerComponent pc = entityManager.getComponent(entity, PlayerComponent.class);
        if (pc == null) {
            pc = new PlayerComponent();
            entityManager.addComponent(entity, pc);
        }
        pc.invincible = playerConfig.invincible;
        pc.infiniteAmmo = playerConfig.infiniteAmmo;
        
        entityManager.addComponent(entity, new NameComponent(playerConfig.nickname));
        
        InventoryComponent inv = entityManager.getComponent(entity, InventoryComponent.class);
        if (inv == null) {
            inv = new InventoryComponent();
            entityManager.addComponent(entity, inv);
        }
        
        if (equipment != null) {
            System.out.println("[EntityFactory] Starting equipment found for player.");
            if (equipment.weapons != null) {
                for (String weaponPrefabPath : equipment.weapons) {
                    System.out.println("[EntityFactory] Adding starting weapon: " + weaponPrefabPath);
                    inv.startingWeapons.add(weaponPrefabPath);
                    EntityPrefab weaponPrefab = prefabService.getPrefab(weaponPrefabPath);
                    if (weaponPrefab != null && weaponPrefab.components.containsKey("Weapon")) {
                        try {
                            WeaponComponent wc = mapper.treeToValue(weaponPrefab.components.get("Weapon"), WeaponComponent.class);
                            wc.magazineAmmo = wc.magazineSize;

                            // AUTO-AMMO SELECTION
                            if (wc.allowedAmmoCategories != null) {
                                System.out.println("[DEBUG] [EntityFactory] Broń " + wc.id + " dopuszczalne kat: " + wc.allowedAmmoCategories);
                                for (String ammoId : inv.ammoCounts.keySet()) {
                                    System.out.println("[DEBUG] [EntityFactory] Sprawdzam amunicję w ekwipunku o ID: " + ammoId);
                                    EntityPrefab ammoPrefab = prefabService.getPrefab("ammunitions/" + ammoId);
                                    if (ammoPrefab != null && ammoPrefab.components.containsKey("Ammo")) {
                                        AmmoComponent ac = mapper.treeToValue(ammoPrefab.components.get("Ammo"), AmmoComponent.class);
                                        System.out.println("[DEBUG] [EntityFactory] Porównuję kat broni z amunicją: '" + wc.allowedAmmoCategories + "' vs '" + ac.category + "'");

                                        if (wc.allowedAmmoCategories.contains(ac.category)) {
                                            System.out.println("[DEBUG] [EntityFactory] DOPASOWANO amunicję " + ammoId);
                                            wc.activeAmmo = ac;
                                            inv.activeAmmoPerCategory.put(ac.category, ammoId);
                                            break;
                                        }
                                    } else {
                                        System.out.println("[DEBUG] [EntityFactory] Nie znaleziono prefabu amunicji lub brak komponentu 'Ammo' dla: " + ammoId);
                                    }
                                }
                            }
                            inv.addWeapon(wc, prefabService, mapper);
                        } catch (Exception e) {
                            System.err.println("[EntityFactory] Error adding weapon: " + e.getMessage());
                        }
                    }
                }
            }
            if (equipment.ammo != null) {
                System.out.println("[EntityFactory] Starting ammo count: " + equipment.ammo.size());
                for (Map.Entry<String, Integer> entry : equipment.ammo.entrySet()) {
                    System.out.println("[EntityFactory] Adding ammo: " + entry.getKey() + " amount: " + entry.getValue());
                    inv.startingAmmo.put(entry.getKey(), entry.getValue());
                    inv.addAmmo(entry.getKey(), entry.getValue());
                }
            }
        }

        if (inv.getActiveWeapon() != null) {
            entityManager.addComponent(entity, inv.getActiveWeapon());
        }

        return entity;
    }

    public Entity createEnemy(String prefabPath, float x, float y) {
        return instantiate(prefabPath, x, y);
    }

    public Entity createNeutral(String prefabPath, float x, float y) {
        return instantiate(prefabPath, x, y);
    }

    public Entity createObject(String prefabPath, float x, float y, boolean pushable, boolean destructible) {
        Entity entity = instantiate(prefabPath, x, y);
        if (entity == null) return null;
        
        if (pushable) {
            if (!entityManager.hasComponent(entity, PushableComponent.class)) {
                entityManager.addComponent(entity, new PushableComponent());
            }
        }
        
        if (!destructible) {
            HealthComponent health = entityManager.getComponent(entity, HealthComponent.class);
            if (health != null) {
                health.isIndestructible = true;
                health.hp = DamageSystem.INDESTRUCTIBLE_HEALTH;
                health.maxHp = DamageSystem.INDESTRUCTIBLE_HEALTH;
            }
        }
        
        return entity;
    }

    public Entity createProjectile(String prefabPath, Entity owner, float x, float y, float angle) {
        Entity projectile = instantiate(prefabPath, x, y);
        if (projectile == null) return null;

        TransformComponent transform = entityManager.getComponent(projectile, TransformComponent.class);
        if (transform != null) transform.rotation = angle;

        VelocityComponent velocity = entityManager.getComponent(projectile, VelocityComponent.class);
        if (velocity != null) {
            float speed = velocity.baseSpeed;
            velocity.vx = (float) Math.cos(Math.toRadians(angle)) * speed;
            velocity.vy = (float) Math.sin(Math.toRadians(angle)) * speed;
        }

        ProjectileComponent pc = entityManager.getComponent(projectile, ProjectileComponent.class);
        if (pc != null) {
            pc.ownerId = owner.getId();
        }

        return projectile;
    }

    public void createExplosion(float x, float y, Color color) {
        for (int i = 0; i < 10; i++) {
            Entity p = entityManager.createEntity();
            entityManager.addComponent(p, new TransformComponent(x, y));
            float vx = (random.nextFloat() - 0.5f) * 200f, vy = (random.nextFloat() - 0.5f) * 200f;
            entityManager.addComponent(p, new VelocityComponent(vx, vy));
            entityManager.addComponent(p, new ObjectRendererComponent(color != null ? color : new Color(1, 0.5f, 0, 1.0f), 2f + random.nextFloat() * 4f, true));
            entityManager.addComponent(p, new ParticleComponent(1.5f, 2.0f));
        }
    }

    public void createShellEjection(float x, float y, float angle) {
        Entity shell = entityManager.createEntity();
        entityManager.addComponent(shell, new TransformComponent(x, y, angle));
        float ejectAngle = angle - 90 + (random.nextFloat() - 0.5f) * 30f;
        float speed = 100f + random.nextFloat() * 50f;
        entityManager.addComponent(shell, new VelocityComponent((float)Math.cos(Math.toRadians(ejectAngle)) * speed, (float)Math.sin(Math.toRadians(ejectAngle)) * speed));
        entityManager.addComponent(shell, new ObjectRendererComponent(Color.GOLD, 1.5f, false));
        entityManager.addComponent(shell, new ParticleComponent(0.5f, 0.8f));
    }

    public void createHealthPickup(float x, float y, float amount) {
        Entity pickup = entityManager.createEntity();
        entityManager.addComponent(pickup, new TransformComponent(x, y));
        entityManager.addComponent(pickup, new ObjectRendererComponent(Color.BLUE, 8f, true));
        entityManager.addComponent(pickup, new ColliderComponent(8f));
        entityManager.addComponent(pickup, new HealthPickupComponent(amount));
    }

    public void createAmmoBox(String ammoPrefabPath, int quantity, float x, float y) {
        Entity entity = instantiate(ammoPrefabPath, x, y);
        if (entity != null) {
            AmmoPickupComponent apc = entityManager.getComponent(entity, AmmoPickupComponent.class);
            if (apc != null) apc.amount = quantity;
        }
    }
}
