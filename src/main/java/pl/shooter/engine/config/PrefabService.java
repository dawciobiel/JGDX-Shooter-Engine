package pl.shooter.engine.config;

import com.badlogic.gdx.Gdx;
import com.fasterxml.jackson.databind.JsonNode;
import com.electronwill.nightconfig.core.Config;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.config.models.EntityPrefab;
import pl.shooter.engine.logging.EngineLoggers;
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
        registerComponent("Steering", SteeringComponent.class);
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
        registerComponent("AmmoPickup", AmmoPickupComponent.class);
        registerComponent("HealthPickup", HealthPickupComponent.class);
        registerComponent("Destructible", DestructibleComponent.class);
        registerComponent("Attack", AttackComponent.class);
        registerComponent("Dialogue", DialogueComponent.class);

        registerComponent("Metadata", MetadataComponent.class);
        registerComponent("ActiveWeaponState", ActiveWeaponState.class);
        registerComponent("ShootingTrait", pl.shooter.engine.ecs.components.ai.ShootingTraitComponent.class);
        registerComponent("MeleeTrait", pl.shooter.engine.ecs.components.ai.MeleeTraitComponent.class);
        registerComponent("MovementTrait", pl.shooter.engine.ecs.components.ai.MovementTraitComponent.class);
        registerComponent("Decision", pl.shooter.engine.ecs.components.ai.DecisionComponent.class);
        registerComponent("Intent", pl.shooter.engine.ecs.components.IntentComponent.class);
    }

    public void registerComponent(String alias, Class<? extends Component> componentClass) {
        componentRegistry.put(alias, componentClass);
    }

    public Class<? extends Component> getComponentClass(String alias) {
        return componentRegistry.get(alias);
    }

    public String getComponentAlias(Class<? extends Component> componentClass) {
        for (Map.Entry<String, Class<? extends Component>> entry : componentRegistry.entrySet()) {
            if (entry.getValue().equals(componentClass)) {
                return entry.getKey();
            }
        }
        return null;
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
        if (prefab == null) {
            return null;
        }

        if (prefab.parent != null && !prefab.parent.isEmpty()) {
            EntityPrefab parentPrefab = getPrefab(prefab.parent, role);
            if (parentPrefab != null) {
                prefab = mergePrefabs(parentPrefab, prefab);
            } else {
            }
        }

        prefabCache.put(prefabId, prefab);
        return prefab;
    }

    private EntityPrefab loadPrefabRaw(String prefabId, String role) {
        if (prefabId.endsWith(".json")) {
            String path = prefabId.startsWith("assets/") ? prefabId : "assets/" + prefabId;
            return configService.loadAssetConfig(path, EntityPrefab.class);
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

    @SuppressWarnings("unchecked")
    private EntityPrefab mergePrefabs(EntityPrefab parent, EntityPrefab child) {
        EntityPrefab merged = new EntityPrefab();
        merged.parent = parent.parent;
        merged.components = new HashMap<>(parent.components);

        EngineLoggers.ECS.debug("Parent components: {}", parent.components.keySet());
        EngineLoggers.ECS.debug("Child components: {}", child.components.keySet());

        for (Map.Entry<String, Object> entry : child.components.entrySet()) {
            String componentName = entry.getKey();
            if (merged.components.containsKey(componentName)) {
                // ... (reszta logiki łączenia)
                Map<String, Object> parentComp = (Map<String, Object>) merged.components.get(componentName);
                Map<String, Object> childComp = (Map<String, Object>) entry.getValue();
                
                EngineLoggers.ECS.debug("Merging component {}: parent={}, child={}", componentName, parentComp, childComp);
                
                Map<String, Object> mergedComp = new HashMap<>(parentComp);
                mergedComp.putAll(childComp);
                merged.components.put(componentName, mergedComp);
                
                EngineLoggers.ECS.debug("Merged result: {}", mergedComp);
            } else {
                EngineLoggers.ECS.debug("Adding new component from child: {}", componentName);
                merged.components.put(componentName, entry.getValue());
            }
        }

        return merged;
    }
}
