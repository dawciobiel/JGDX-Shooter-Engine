package pl.shooter.engine.config;

import com.badlogic.gdx.Gdx;
import com.fasterxml.jackson.databind.JsonNode;
import com.electronwill.nightconfig.core.Config;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.config.models.EntityPrefab;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.ecs.components.*;

import java.util.*;

/**
 * Service for managing Entity Prefabs and Component registration.
 * Handles prefab loading, composition via templates, and component mapping.
 */
public class PrefabService {
    private final ConfigService configService;
    private final ObjectMapper mapper;
    private final Map<String, Class<? extends Component>> componentRegistry = new HashMap<>();
    private final Map<String, EntityPrefab> prefabCache = new HashMap<>();
    private final ThreadLocal<Set<String>> loadingStack = ThreadLocal.withInitial(HashSet::new);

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
        registerComponent("ScoreValue", ScoreValueComponent.class);
        registerComponent("Name", NameComponent.class);
        registerComponent("AimProfile", AimProfileComponent.class);
        registerComponent("AmmoPickup", AmmoPickupComponent.class);
        registerComponent("HealthPickup", HealthPickupComponent.class);
        registerComponent("UsableItem", UsableItemComponent.class);
        registerComponent("LootDrop", LootDropComponent.class);
        registerComponent("Destructible", DestructibleComponent.class);
        registerComponent("Attack", AttackComponent.class);
        registerComponent("Dialogue", DialogueComponent.class);
        registerComponent("Burning", BurningComponent.class);

        registerComponent("Metadata", MetadataComponent.class);
        registerComponent("BehaviorTree", pl.shooter.engine.ecs.components.ai.BehaviorTreeComponent.class);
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
     * Loads a prefab and resolves its composition/inheritance.
     * Supports both 'templates' (composition) and 'parent' (inheritance).
     * @param prefabId Path to the prefab file, or a bare prefab directory name.
     * @return Fully merged EntityPrefab.
     */
    public EntityPrefab getPrefab(String prefabId) {
        if (prefabCache.containsKey(prefabId)) {
            return prefabCache.get(prefabId);
        }

        if (loadingStack.get().contains(prefabId)) {
            EngineLoggers.ECS.error("Circular dependency detected while loading prefab: {}", prefabId);
            return null;
        }

        loadingStack.get().add(prefabId);
        try {
            EntityPrefab rawPrefab = loadPrefabRaw(prefabId);
            if (rawPrefab == null) {
                return null;
            }

            EntityPrefab merged = new EntityPrefab();
            merged.version = rawPrefab.version;
            merged.type = rawPrefab.type;
            merged.components = new HashMap<>();

            // 1. Resolve 'parent' (Legacy support)
            if (rawPrefab.parent != null && !rawPrefab.parent.isEmpty()) {
                EntityPrefab parent = getPrefab(rawPrefab.parent);
                if (parent != null) {
                    merged = mergePrefabs(merged, parent);
                }
            }

            // 2. Resolve 'templates' (Modern compositional support)
            if (rawPrefab.templates != null && !rawPrefab.templates.isEmpty()) {
                for (String templateId : rawPrefab.templates) {
                    EntityPrefab template = getPrefab(templateId);
                    if (template != null) {
                        merged = mergePrefabs(merged, template);
                    }
                }
            }

            // 3. Merge current prefab components on top
            merged = mergePrefabs(merged, rawPrefab);

            prefabCache.put(prefabId, merged);
            return merged;
        } finally {
            loadingStack.get().remove(prefabId);
        }
    }

    /**
     * Reads one prefab file, before any template or parent merging.
     * <p>
     * A path ending in {@code .json} is a full path from the repository root and is used as given.
     * That is how every reference in the repository is written, so it is the path that matters. Until
     * 2026-08-01 this also prepended {@code assets/} when it was missing, which is why 280 references
     * in the data had been written the short way and nine the long way, with nothing to say which was
     * intended.
     * <p>
     * A bare id such as {@code ENEMY_zombie_runner} resolves to the one directory prefabs live in.
     * This used to compose the directory from an {@code entityRoles} table in {@code engine.toml}
     * ({@code ENEMY → enemies}) and append {@code /data/config.json}, which was wrong twice over: the
     * role directories were never created, and prefab files are named {@code config.json} directly.
     * Neither branch could ever load anything; nothing noticed because nothing uses bare ids.
     */
    private EntityPrefab loadPrefabRaw(String prefabId) {
        if (prefabId.endsWith(".json")) {
            // Full path, like every other reference; ConfigLoader rejects a relative one.
            return configService.loadAssetConfig(prefabId, EntityPrefab.class);
        }

        var paths = configService.getEngineConfig().paths;
        String fullPath = paths.assetsRoot + "/" + paths.entities + "/prefabs/" + prefabId + "/config.json";
        return configService.loadAssetConfig(fullPath, EntityPrefab.class);
    }

    @SuppressWarnings("unchecked")
    private EntityPrefab mergePrefabs(EntityPrefab base, EntityPrefab overlay) {
        if (base.components == null) base.components = new HashMap<>();
        if (overlay.components == null) return base;

        for (Map.Entry<String, Object> entry : overlay.components.entrySet()) {
            String componentName = entry.getKey();
            Object overlayValue = entry.getValue();

            if (base.components.containsKey(componentName)) {
                Object baseValue = base.components.get(componentName);
                base.components.put(componentName, deepMerge(baseValue, overlayValue));
            } else {
                base.components.put(componentName, overlayValue);
            }
        }

        if (overlay.type != null) base.type = overlay.type;
        return base;
    }

    /**
     * Returns a copy of {@code components} with {@code overrides} deep-merged on top, using the
     * same precedence rules as prefab composition (overlay wins for lists and scalars).
     *
     * <p>Neither argument is modified: prefabs resolved by {@link #getPrefab} are cached and
     * shared by every instance, so per-instance overrides must never mutate them.</p>
     *
     * @param components resolved prefab components (may be {@code null})
     * @param overrides  component alias &rarr; field values (may be {@code null} or empty)
     */
    public static Map<String, Object> withOverrides(Map<String, Object> components, Map<String, Object> overrides) {
        Map<String, Object> merged = components != null ? new HashMap<>(components) : new HashMap<>();
        if (overrides == null || overrides.isEmpty()) return merged;

        for (Map.Entry<String, Object> entry : overrides.entrySet()) {
            String alias = entry.getKey();
            Object base = merged.get(alias);
            merged.put(alias, base != null ? deepMerge(base, entry.getValue()) : entry.getValue());
        }
        return merged;
    }

    @SuppressWarnings("unchecked")
    private static Object deepMerge(Object base, Object overlay) {
        if (base instanceof Map && overlay instanceof Map) {
            Map<String, Object> baseMap = (Map<String, Object>) base;
            Map<String, Object> overlayMap = (Map<String, Object>) overlay;
            Map<String, Object> mergedMap = new HashMap<>(baseMap);
            
            for (Map.Entry<String, Object> entry : overlayMap.entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();
                if (mergedMap.containsKey(key)) {
                    mergedMap.put(key, deepMerge(mergedMap.get(key), value));
                } else {
                    mergedMap.put(key, value);
                }
            }
            return mergedMap;
        }
        // For Lists, Primitives, or if types don't match, the overlay wins
        return overlay;
    }
}
