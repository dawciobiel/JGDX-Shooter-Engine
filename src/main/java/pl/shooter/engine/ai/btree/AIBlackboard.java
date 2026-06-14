package pl.shooter.engine.ai.btree;

import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.world.GameMap;

/**
 * The "Memory" and context for a specific AI entity.
 * Passed to all Behavior Tree tasks to allow them to perceive and interact with the world.
 */
public class AIBlackboard {
    public Entity entity;
    public EntityManager entityManager;
    public EventBus eventBus;
    public GlobalBlackboard global;
    public GameMap map;

    // Shared data (Local to this entity's mind)
    public Entity target;
    public float lastSeenTargetTime;
    public Vector2 investigationPos; // Position shared by an ally
    
    public AIBlackboard(Entity entity, EntityManager entityManager, EventBus eventBus, GlobalBlackboard global) {
        this(entity, entityManager, eventBus, global, null);
    }

    public AIBlackboard(Entity entity, EntityManager entityManager, EventBus eventBus, GlobalBlackboard global, GameMap map) {
        this.entity = entity;
        this.entityManager = entityManager;
        this.eventBus = eventBus;
        this.global = global;
        this.map = map;
    }
}
