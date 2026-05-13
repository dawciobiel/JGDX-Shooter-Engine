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
        registerComponent("Renderer", RendererComponent.class);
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
        registerComponent("ActiveWeaponState", ActiveWeaponState.class);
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
    public EntityPrefab getPrefab(String prefabId, String role) {
        if (prefabCache.containsKey(prefabId)) {
            return prefabCache.get(prefabId);
        }

        EntityPrefab prefab = loadPrefabRaw(prefabId, role);
        if (prefab == null) return null;

        if (prefab.parent != null && !prefab.parent.isEmpty()) {
            // Inherit role from parent if not specified
            EntityPrefab parentPrefab = getPrefab(prefab.parent, role);
            if (parentPrefab != null) {
                prefab = mergePrefabs(parentPrefab, prefab);
            }
        }

        prefabCache.put(prefabId, prefab);
        return prefab;
    }

    private EntityPrefab loadPrefabRaw(String prefabId, String role) {
        if (prefabId.endsWith(".json")) {
            return configService.loadAssetConfig("assets/" + prefabId, EntityPrefab.class);
        }

        var config = configService.getEngineConfig();
        String assetsRoot = config.paths.assetsRoot;
        String entitiesDir = config.paths.entities;
        
        // Use role mapping if available
        String roleDir = config.entityRoles.getOrDefault(role != null ? role.toUpperCase() : "OBJECT", "");
        
        String fullPath;
        if (!roleDir.isEmpty()) {
            fullPath = assetsRoot + "/" + entitiesDir + "/" + roleDir + "/" + prefabId + "/data/config.json";
        } else {
            fullPath = assetsRoot + "/" + entitiesDir + "/" + prefabId + "/data/config.json";
        }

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
