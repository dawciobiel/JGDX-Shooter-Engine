package pl.shooter.engine.config.loader;

import com.electronwill.nightconfig.core.Config;
import pl.shooter.engine.config.ConfigMapper;
import pl.shooter.engine.config.models.EntityPrefab;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.RendererComponent;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.graphics.CharacterRendererFactory;
import pl.shooter.engine.logging.EngineLoggers;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;

import java.util.Map;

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
        // Map the main prefab using the ConfigMapper
        EntityPrefab config = mapper.map(node.getConfig(), EntityPrefab.class);

        // Resolve inheritance if parent is specified
        if (config.parent != null && !config.parent.isEmpty()) {
            EntityPrefab parentPrefab = prefabService.getPrefab(config.parent, role);
            if (parentPrefab != null) {
                // Merge parent components that are not present in child
                if (parentPrefab.components != null) {
                    if (config.components == null) {
                        config.components = new java.util.HashMap<>(parentPrefab.components);
                    } else {
                        for (Map.Entry<String, Object> entry : parentPrefab.components.entrySet()) {
                            config.components.putIfAbsent(entry.getKey(), entry.getValue());
                        }
                    }
                }
            }
        }

        if (config.version == null || !config.version.startsWith("1.")) {
            logger.warn("Potentially unsupported entity config version: {}. Expected 1.x.x", config.version);
        }

        Entity entity = entityManager.createEntity();

        if (config.components != null) {
            for (Map.Entry<String, Object> entry : config.components.entrySet()) {
                String alias = entry.getKey();

                Class<? extends Component> compClass = prefabService.getComponentClass(alias);
                if (compClass != null) {
                    try {
                        Component component = mapper.map(entry.getValue(), compClass);
                        entityManager.addComponent(entity, component);
                    } catch (Exception e) {
                        logger.error("Error building component: {} for entity role: {}. Reason: {}", alias, role, e.getMessage());
                    }
                } else {
                    logger.warn("Unknown component alias: '{}' in entity type: {}. The alias is not registered in PrefabService.", alias, role);
                }
            }
        }

        postProcess(entity);
        return entity;
    }


    private void postProcess(Entity entity) {
        RendererComponent rc = entityManager.getComponent(entity, RendererComponent.class);
        if (rc != null && rc.renderer == null) {
            rc.renderer = CharacterRendererFactory.create(rc, engineConfig);
        }

        SteeringComponent sc = entityManager.getComponent(entity, SteeringComponent.class);
        if (sc != null) {
            sc.transform = entityManager.getComponent(entity, TransformComponent.class);
            sc.velocity = entityManager.getComponent(entity, VelocityComponent.class);
        }
    }

    @Override
    public String type() {
        return role;
    }
}
