package pl.shooter.engine.config;

import com.badlogic.gdx.Gdx;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import pl.shooter.engine.config.models.EntityPrefab;
import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.ecs.components.*;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Service for managing Entity Prefabs and Component registration.
 * Handles prefab loading, inheritance resolution, and component mapping.
 */
public class PrefabService {
    private final ConfigService configService;
    private final ObjectMapper mapper;
    private final Map<String, Class<? extends Component>> componentRegistry = new HashMap<>();
    private final Map<String, EntityPrefab> prefabCache = new HashMap<>();

    public PrefabService(ConfigService configService) {
        this.configService = configService;
        this.mapper = JsonService.getMapper();
        registerDefaultComponents();
    }

    private void registerDefaultComponents() {
        registerComponent("Transform", TransformComponent.class);
        registerComponent("Velocity", VelocityComponent.class);
        registerComponent("Health", HealthComponent.class);
        registerComponent("ObjectRenderer", ObjectRendererComponent.class);
        registerComponent("Texture", TextureComponent.class);
        registerComponent("Animation", AnimationComponent.class);
        registerComponent("AI", AIComponent.class);
        registerComponent("Collider", ColliderComponent.class);
        registerComponent("Weapon", WeaponComponent.class);
        registerComponent("Player", PlayerComponent.class);
        registerComponent("Inventory", InventoryComponent.class);
        registerComponent("Sound", SoundComponent.class);
        registerComponent("Interactable", InteractableComponent.class);
        registerComponent("Trigger", TriggerComponent.class);
        registerComponent("Door", DoorComponent.class);
        registerComponent("Obstacle", ObstacleComponent.class);
        registerComponent("Pushable", PushableComponent.class);
        registerComponent("Particle", ParticleComponent.class);
        registerComponent("Projectile", ProjectileComponent.class);
        registerComponent("Score", ScoreComponent.class);
        registerComponent("Name", NameComponent.class);
        registerComponent("AimProfile", AimProfileComponent.class);
        registerComponent("Ammo", AmmoComponent.class);
        registerComponent("AmmoPickup", AmmoPickupComponent.class);
        registerComponent("HealthPickup", HealthPickupComponent.class);
        registerComponent("CharacterRenderer", CharacterRendererComponent.class);
    }

    public void registerComponent(String alias, Class<? extends Component> componentClass) {
        componentRegistry.put(alias, componentClass);
    }

    public Class<? extends Component> getComponentClass(String alias) {
        return componentRegistry.get(alias);
    }

    /**
     * Loads a prefab and resolves its inheritance.
     * @param prefabPath Path relative to assets/shared/entities/ or absolute asset path.
     * @return Fully merged EntityPrefab.
     */
    public EntityPrefab getPrefab(String prefabPath) {
        if (prefabCache.containsKey(prefabPath)) {
            return prefabCache.get(prefabPath);
        }

        EntityPrefab prefab = loadPrefabRaw(prefabPath);
        if (prefab == null) return null;

        if (prefab.parent != null && !prefab.parent.isEmpty()) {
            EntityPrefab parentPrefab = getPrefab(prefab.parent);
            if (parentPrefab != null) {
                prefab = mergePrefabs(parentPrefab, prefab);
            }
        }

        prefabCache.put(prefabPath, prefab);
        return prefab;
    }

    private EntityPrefab loadPrefabRaw(String prefabId) {
        // Special case: direct file path
        if (prefabId.endsWith(".json")) {
            return configService.loadAssetConfig("assets/" + prefabId, EntityPrefab.class);
        }

        // Standard path: assets/entities/<prefabId>/data/config.json
        var paths = configService.getEngineConfig().paths;
        String assetsRoot = paths.assetsRoot;
        String entitiesDir = paths.entities;
        String fullPath = assetsRoot + "/" + entitiesDir + "/" + prefabId + "/data/config.json";

        return configService.loadAssetConfig(fullPath, EntityPrefab.class);
    }

    private EntityPrefab mergePrefabs(EntityPrefab parent, EntityPrefab child) {
        EntityPrefab merged = new EntityPrefab();
        merged.parent = parent.parent; // Keep track of ultimate ancestor if needed
        merged.components = new HashMap<>(parent.components);

        for (Map.Entry<String, JsonNode> entry : child.components.entrySet()) {
            String componentName = entry.getKey();
            JsonNode childComponentData = entry.getValue();

            if (merged.components.containsKey(componentName)) {
                JsonNode parentComponentData = merged.components.get(componentName);
                merged.components.put(componentName, mergeNodes(parentComponentData, childComponentData));
            } else {
                merged.components.put(componentName, childComponentData);
            }
        }

        return merged;
    }

    private JsonNode mergeNodes(JsonNode mainNode, JsonNode updateNode) {
        if (mainNode.isObject() && updateNode.isObject()) {
            ObjectNode mainObject = (ObjectNode) mainNode.deepCopy();
            Iterator<Map.Entry<String, JsonNode>> fields = updateNode.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                String fieldName = field.getKey();
                JsonNode value = field.getValue();
                
                if (mainObject.has(fieldName)) {
                    mainObject.set(fieldName, mergeNodes(mainObject.get(fieldName), value));
                } else {
                    mainObject.set(fieldName, value);
                }
            }
            return mainObject;
        }
        return updateNode.deepCopy();
    }
}
