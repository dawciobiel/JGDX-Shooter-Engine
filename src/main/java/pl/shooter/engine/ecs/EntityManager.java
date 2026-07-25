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
        }
    }

    /**
     * Removes an entity and all its components.
     */
    public void removeEntity(Entity entity) {
        entities.remove(entity);
        entitiesById.remove(entity.getId());
        componentsByEntity.remove(entity.getId());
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
        List<Entity> result = new ArrayList<>();
        for (Entity entity : entities) {
            boolean matches = true;
            for (Class<? extends Component> clazz : componentClasses) {
                if (!hasComponent(entity, clazz)) {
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
