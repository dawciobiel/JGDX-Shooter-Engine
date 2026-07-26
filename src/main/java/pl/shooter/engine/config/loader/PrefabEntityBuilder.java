package pl.shooter.engine.config.loader;

import java.util.Map;

import org.slf4j.Logger;

import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.ConfigMapper;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.models.EntityPrefab;
import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.AnimationComponent;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.RendererComponent;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.graphics.CharacterRendererFactory;
import pl.shooter.engine.logging.EngineLoggers;

/**
 * Generic builder for entities defined by a prefab config.
 * Constructs an ECS Entity and populates it with components from the config.
 */
public class PrefabEntityBuilder implements EntityBuilder<Entity> {
    private static final Logger logger = EngineLoggers.ECS;
    private final String role;
    private final EntityManager entityManager;
    private final PrefabService prefabService;
    private final ConfigMapper mapper;
    private final EngineConfig engineConfig;

    public PrefabEntityBuilder(String role, EntityManager entityManager, PrefabService prefabService, EngineConfig engineConfig) {
        this.role = role;
        this.entityManager = entityManager;
        this.prefabService = prefabService;
        this.engineConfig = engineConfig;
        this.mapper = new ConfigMapper(JsonService.getMapper());
    }

    @Override
    public Entity build(ConfigNode node, AssetLoader assets) {
        return build(node, assets, null);
    }

    @Override
    public Entity build(ConfigNode node, AssetLoader assets, Map<String, Object> componentOverrides) {
        // Get the fully resolved prefab from PrefabService using the node's path
        EntityPrefab config = prefabService.getPrefab(node.getPath(), role);
        
        if (config == null) {
            logger.error("Failed to resolve prefab for path: {} and role: {}. Falling back to raw mapping.", node.getPath(), role);
            config = mapper.map(node.getConfig(), EntityPrefab.class);
        }

        if (config.version == null || !config.version.startsWith("1.")) {
            logger.warn("Potentially unsupported entity config version: {}. Expected 1.x.x", config.version);
        }

        Entity entity = entityManager.createEntity();

        // Per-instance overrides (e.g. from a Tiled object) win over the resolved prefab. They are
        // merged into a copy here, before the components are built, so postProcess() and every
        // system downstream only ever see the final values.
        boolean hasOverrides = componentOverrides != null && !componentOverrides.isEmpty();
        Map<String, Object> components = hasOverrides
                ? PrefabService.withOverrides(config.components, componentOverrides)
                : config.components;

        if (components != null) {
            for (Map.Entry<String, Object> entry : components.entrySet()) {
                String alias = entry.getKey();

                Class<? extends Component> compClass = prefabService.getComponentClass(alias);
                if (compClass != null) {
                    try {
                        Component component = mapper.map(entry.getValue(), compClass);
                        entityManager.addComponent(entity, component);
                        logger.trace("Added component {} to entity {}", alias, entity.getId());
                    } catch (Exception e) {
                        logger.error("Error building component: {} for entity role: {}. Reason: {}", alias, role, e.getMessage());
                    }
                } else {
                    logger.warn("Unknown component alias: '{}' in entity type: {}. The alias is not registered in PrefabService.", alias, role);
                }
            }
        }

        postProcess(entity, assets);
        return entity;
    }


    private void postProcess(Entity entity, AssetLoader assets) {
        AssetService assetService = assets != null ? assets.getAssetService() : null;

        // Initialize runtime-only fields for HealthComponent to ensure clean state
        HealthComponent health = entityManager.getComponent(entity, HealthComponent.class);
        if (health != null) {
            health.damageNumberCooldown = 0f;
            health.hitFlashTimer = 0f;
            health.isDead = false;
            health.deathTimer = 0f;
        }

        RendererComponent rc = entityManager.getComponent(entity, RendererComponent.class);
        if (rc != null && rc.renderer == null) {
            rc.renderer = CharacterRendererFactory.create(rc, engineConfig, assetService);
        }

        if ("SPRITE".equalsIgnoreCase(engineConfig.rendererMode)) {
            AnimationComponent anim = entityManager.getComponent(entity, AnimationComponent.class);
            if (anim != null && assetService != null) {
                initializeAnimations(anim, assetService);
            }
        }

        SteeringComponent sc = entityManager.getComponent(entity, SteeringComponent.class);
        if (sc != null) {
            sc.transform = entityManager.getComponent(entity, TransformComponent.class);
            sc.velocity = entityManager.getComponent(entity, VelocityComponent.class);
        }
    }

    private void initializeAnimations(AnimationComponent anim, AssetService assetService) {
        if (anim == null || anim.config == null || anim.config.isEmpty()) return;

        for (Map.Entry<AnimationComponent.State, AnimationComponent.AnimationData> entry : anim.config.entrySet()) {
            AnimationComponent.State state = entry.getKey();
            AnimationComponent.AnimationData data = entry.getValue();

            if ("ATLAS".equalsIgnoreCase(data.type)) {
                if (data.path == null || data.path.isEmpty()) {
                    throw new IllegalStateException("Animation state '" + state + "' of type 'ATLAS' is missing 'path' (atlas file path).");
                }
                if (data.region == null || data.region.isEmpty()) {
                    throw new IllegalStateException("Animation state '" + state + "' of type 'ATLAS' is missing 'region' (region name prefix).");
                }

                String resolvedPath = assetService.resolvePath(data.path, "sprites");
                if (resolvedPath == null) {
                    throw new IllegalStateException("Animation atlas file not found for state '" + state + "': " + data.path);
                }

                com.badlogic.gdx.graphics.g2d.TextureAtlas atlas = assetService.getAtlas(resolvedPath);
                com.badlogic.gdx.utils.Array<com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion> regions = atlas.findRegions(data.region);
                if (regions == null || regions.size == 0) {
                    throw new IllegalStateException("No regions found with name prefix '" + data.region + "' in atlas: " + resolvedPath);
                }

                com.badlogic.gdx.graphics.g2d.Animation<com.badlogic.gdx.graphics.g2d.TextureRegion> animation = 
                    new com.badlogic.gdx.graphics.g2d.Animation<>(data.frameDuration, regions);
                anim.addAnimation(state, animation);
            } else {
                logger.warn("Animation type '{}' is not supported in this sprite implementation (only 'ATLAS' is supported).", data.type);
            }
        }
    }

    @Override
    public String type() {
        return role;
    }
}
