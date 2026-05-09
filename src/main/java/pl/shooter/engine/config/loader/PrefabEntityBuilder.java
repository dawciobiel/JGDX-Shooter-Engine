package pl.shooter.engine.config.loader;

import pl.shooter.engine.config.models.EntityConfig;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.RendererComponent;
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
    private final ObjectMapper mapper;
    private final EngineConfig engineConfig;

    public PrefabEntityBuilder(String role, EntityManager entityManager, PrefabService prefabService, EngineConfig engineConfig) {
        this.role = role;
        this.entityManager = entityManager;
        this.prefabService = prefabService;
        this.engineConfig = engineConfig;
        this.mapper = JsonService.getMapper();
    }

    @Override
    public Entity build(ConfigNode node, AssetLoader assets) {
        EntityConfig config = mapper.convertValue(node.asMap(), EntityConfig.class);
        
        if (!"1.0.0".equals(config.version)) {
            throw new IllegalStateException("Unsupported entity config version: " + config.version);
        }

        Entity entity = entityManager.createEntity();
        
        if (config.components != null) {
            for (Map.Entry<String, com.fasterxml.jackson.databind.JsonNode> entry : config.components.entrySet()) {
                Class<? extends Component> compClass = prefabService.getComponentClass(entry.getKey());
                if (compClass != null) {
                    try {
                        Component component = mapper.treeToValue(entry.getValue(), compClass);
                        entityManager.addComponent(entity, component);
                    } catch (Exception e) {
                        logger.error("Error building component: {} for entity role: {}. Reason: {}", entry.getKey(), role, e.getMessage());
                    }
                } else {
                    logger.warn("Unknown component alias: {} in entity type: {}", entry.getKey(), role);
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
    }

    @Override
    public String type() {
        return role;
    }
}
