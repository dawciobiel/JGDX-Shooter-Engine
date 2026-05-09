package pl.shooter.engine.config.loader;

import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.RendererComponent;
import pl.shooter.engine.graphics.CharacterRendererFactory;
import pl.shooter.engine.logging.EngineLoggers;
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

    public PrefabEntityBuilder(String role, EntityManager entityManager, PrefabService prefabService) {
        this.role = role;
        this.entityManager = entityManager;
        this.prefabService = prefabService;
        this.mapper = JsonService.getMapper();
    }

    @Override
    public Entity build(ConfigNode node, AssetLoader assets) {
        Entity entity = entityManager.createEntity();
        
        ConfigNode components = node.getNode("components");
        for (String key : components.asMap().keySet()) {
            Class<? extends Component> compClass = prefabService.getComponentClass(key);
            if (compClass != null) {
                try {
                    // Convert the sub-node back to a tree for Jackson deserialization
                    Map<String, Object> compData = components.getNode(key).asMap();
                    Component component = mapper.convertValue(compData, compClass);
                    entityManager.addComponent(entity, component);
                } catch (Exception e) {
                    logger.error("Error building component: {} for entity role: {}. Reason: {}", key, role, e.getMessage());
                }
            } else {
                logger.warn("Unknown component alias: {} in entity type: {}", key, role);
            }
        }

        // Post-process: Initialize specific engine logic (e.g., renderers)
        postProcess(entity);

        return entity;
    }

    private void postProcess(Entity entity) {
        RendererComponent rc = entityManager.getComponent(entity, RendererComponent.class);
        if (rc != null && rc.renderer == null) {
            rc.renderer = CharacterRendererFactory.create(rc);
        }
    }

    @Override
    public String type() {
        return role;
    }
}
