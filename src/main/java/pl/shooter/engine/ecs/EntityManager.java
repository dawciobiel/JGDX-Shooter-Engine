package pl.shooter.engine.ecs;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Manages all entities and their components.
 */
public class EntityManager {
    private final AtomicInteger nextEntityId = new AtomicInteger(1);
    private final Set<Entity> entities = new HashSet<>();
    // O(1) id -> Entity lookup, kept in lockstep with `entities` in every lifecycle method.
    private final Map<Integer, Entity> entitiesById = new HashMap<>();
    private final Map<Integer, Map<Class<? extends Component>, Component>> componentsByEntity = new HashMap<>();
    // Reverse index: component type -> entities that currently have it. Kept in lockstep with
    // componentsByEntity in addComponent/removeComponent/removeEntity/clear. Lets
    // getEntitiesWithComponents drive the scan from the rarest component's entities instead of
    // scanning every entity (O(n_rarest) instead of O(n_total) per query).
    private final Map<Class<? extends Component>, Set<Entity>> entitiesByComponent = new HashMap<>();

    /**
     * Creates a new entity with a unique ID.
     */
    public Entity createEntity() {
        Entity entity = new Entity(nextEntityId.getAndIncrement());
        entities.add(entity);
        entitiesById.put(entity.getId(), entity);
        componentsByEntity.put(entity.getId(), new HashMap<>());
        return entity;
    }

    /**
     * Restores an entity with a specific ID (used during loading).
     */
    public Entity restoreEntity(int id) {
        Entity entity = new Entity(id);
        entities.add(entity);
        entitiesById.put(id, entity);
        componentsByEntity.put(id, new HashMap<>());
        return entity;
    }

    /**
     * Sets the ID to be used for the next created entity.
     */
    public void setNextEntityId(int id) {
        nextEntityId.set(id);
    }

    /**
     * Clears all entities and components from the system.
     */
    public void clear() {
        entities.clear();
        entitiesById.clear();
        componentsByEntity.clear();
        entitiesByComponent.clear();
        nextEntityId.set(1);
    }

    /**
     * Gets all components attached to an entity.
     */
    public Map<Class<? extends Component>, Component> getComponents(Entity entity) {
        return componentsByEntity.getOrDefault(entity.getId(), Collections.emptyMap());
    }

    /**
     * Checks if an entity is still active in the system.
     */
    public boolean isValid(Entity entity) {
        if (entity == null) return false;
        return entities.contains(entity);
    }

    public Entity getEntityById(int id) {
        return entitiesById.get(id);
    }

    /**
     * Adds a component to an entity.
     */
    public <T extends Component> void addComponent(Entity entity, T component) {
        Map<Class<? extends Component>, Component> entityComponents = componentsByEntity.get(entity.getId());
        if (entityComponents != null) {
            entityComponents.put(component.getClass(), component);
            entitiesByComponent.computeIfAbsent(component.getClass(), k -> new HashSet<>()).add(entity);
        }
    }

    /**
     * Gets a component from an entity.
     */
    public <T extends Component> T getComponent(Entity entity, Class<T> componentClass) {
        Map<Class<? extends Component>, Component> entityComponents = componentsByEntity.get(entity.getId());
        if (entityComponents == null) return null;
        return componentClass.cast(entityComponents.get(componentClass));
    }

    /**
     * Checks if an entity has a specific component.
     */
    public boolean hasComponent(Entity entity, Class<? extends Component> componentClass) {
        Map<Class<? extends Component>, Component> entityComponents = componentsByEntity.get(entity.getId());
        return entityComponents != null && entityComponents.containsKey(componentClass);
    }

    /**
     * Removes a specific component from an entity.
     */
    public void removeComponent(Entity entity, Class<? extends Component> componentClass) {
        Map<Class<? extends Component>, Component> entityComponents = componentsByEntity.get(entity.getId());
        if (entityComponents != null) {
            entityComponents.remove(componentClass);
            Set<Entity> withComponent = entitiesByComponent.get(componentClass);
            if (withComponent != null) {
                withComponent.remove(entity);
            }
        }
    }

    /**
     * Removes an entity and all its components.
     */
    public void removeEntity(Entity entity) {
        entities.remove(entity);
        entitiesById.remove(entity.getId());
        Map<Class<? extends Component>, Component> entityComponents = componentsByEntity.remove(entity.getId());
        if (entityComponents != null) {
            for (Class<? extends Component> componentClass : entityComponents.keySet()) {
                Set<Entity> withComponent = entitiesByComponent.get(componentClass);
                if (withComponent != null) {
                    withComponent.remove(entity);
                }
            }
        }
    }

    /**
     * Returns a collection of all active entities.
     */
    public Set<Entity> getAllEntities() {
        return Collections.unmodifiableSet(entities);
    }

    /**
     * Returns entities that possess a specific set of components.
     */
    @SafeVarargs
    public final List<Entity> getEntitiesWithComponents(Class<? extends Component>... componentClasses) {
        // No constraints: every active entity matches (preserves the original contract).
        if (componentClasses.length == 0) {
            return new ArrayList<>(entities);
        }

        // Drive the scan from the rarest required component's entity set. If any required
        // component has no entities at all, the intersection is necessarily empty.
        Set<Entity> smallest = entitiesByComponent.get(componentClasses[0]);
        if (smallest == null || smallest.isEmpty()) {
            return new ArrayList<>();
        }
        for (int i = 1; i < componentClasses.length; i++) {
            Set<Entity> set = entitiesByComponent.get(componentClasses[i]);
            if (set == null || set.isEmpty()) {
                return new ArrayList<>();
            }
            if (set.size() < smallest.size()) {
                smallest = set;
            }
        }

        // Iterate only the rarest component's entities; keep those present in every other set.
        List<Entity> result = new ArrayList<>();
        for (Entity entity : smallest) {
            boolean matches = true;
            for (Class<? extends Component> clazz : componentClasses) {
                Set<Entity> set = entitiesByComponent.get(clazz);
                if (set != smallest && !set.contains(entity)) {
                    matches = false;
                    break;
                }
            }
            if (matches) {
                result.add(entity);
            }
        }
        return result;
    }
}
