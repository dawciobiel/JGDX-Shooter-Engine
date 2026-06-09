package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.ai.steer.behaviors.FollowPath;
import com.badlogic.gdx.ai.steer.utils.paths.LinePath;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.pathfinding.Node;
import pl.shooter.engine.ai.pathfinding.NavigationGraph;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.world.GameMap;

import java.util.ArrayList;
import java.util.List;

/**
 * Advanced AI System using GDX AI Steering and Pathfinding.
 */
public class AISystem extends GameSystem {
    private final EventBus eventBus;
    private GameMap map;
    private NavigationGraph graph;

    public AISystem(EntityManager entityManager, EventBus eventBus) {
        super(entityManager);
        this.eventBus = eventBus;
    }

    public void setMap(GameMap map) { this.map = map; }
    public void setGraph(NavigationGraph graph) { this.graph = graph; }

    @Override
    public void update(float deltaTime) {
        List<Entity> aiEntities = entityManager.getEntitiesWithComponents(AIComponent.class, TransformComponent.class, SteeringComponent.class);
        List<Entity> allEntities = entityManager.getEntitiesWithComponents(TransformComponent.class, ColliderComponent.class);
        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class);

        if (players.isEmpty()) {
            return;
        }
        Entity player = players.getFirst();
        TransformComponent playerTrans = entityManager.getComponent(player, TransformComponent.class);
        HealthComponent playerHealth = entityManager.getComponent(player, HealthComponent.class);

        for (Entity entity : aiEntities) {
            // If the entity has a Behavior Tree, skip the legacy AISystem logic for it
            if (entityManager.hasComponent(entity, pl.shooter.engine.ecs.components.ai.BehaviorTreeComponent.class)) {
                continue;
            }

            AIComponent ai = entityManager.getComponent(entity, AIComponent.class);
            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
            SteeringComponent steering = entityManager.getComponent(entity, SteeringComponent.class);
            VelocityComponent v = entityManager.getComponent(entity, VelocityComponent.class);
            
            float dist = Vector2.dst(t.x, t.y, playerTrans.x, playerTrans.y);
            boolean playerDetected = dist < ai.detectRange;
            
            if (playerHealth == null || playerHealth.isDead) {
                steering.behavior = null;
                v.vx *= 0.9f;
                v.vy *= 0.9f;
                continue;
            }

            // Determine active state: if WANDER unit sees player, it CHASES
            AIComponent.Behavior activeBehavior = ai.behavior;
            if (ai.behavior == AIComponent.Behavior.WANDER && playerDetected) {
                activeBehavior = AIComponent.Behavior.CHASE;
            }

            if (activeBehavior == AIComponent.Behavior.CHASE && dist < 400f) {
                steering.maxLinearSpeed = v.baseSpeed;
                // 1. Path Following vs Direct Seek
                if (ai.currentPath != null && ai.currentPath.getCount() > 1) {
                    if (ai.pathUpdated || steering.behavior == null || !(steering.behavior instanceof FollowPath)) {
                        com.badlogic.gdx.utils.Array<Vector2> waypoints = new com.badlogic.gdx.utils.Array<>();
                        for (Node node : ai.currentPath) waypoints.add(new Vector2(node.x * 32 + 16, node.y * 32 + 16));
                        LinePath<Vector2> path = new LinePath<Vector2>(waypoints, false);
                        // pathOffset = 25f, predictionTime = 0.2s
                        steering.behavior = new FollowPath<>(steering, path, 25f, 0.2f);
                        ai.pathUpdated = false;
                    }
                } else {
                    // Direct seek to player if close
                    if (steering.behavior == null || !(steering.behavior instanceof com.badlogic.gdx.ai.steer.behaviors.Seek)) {
                        steering.behavior = new com.badlogic.gdx.ai.steer.behaviors.Seek<>(steering, new SimpleLocation(playerTrans.x, playerTrans.y));
                    } else {
                        ((SimpleLocation)((com.badlogic.gdx.ai.steer.behaviors.Seek<Vector2>)steering.behavior).getTarget()).set(playerTrans.x, playerTrans.y);
                    }
                }
            } else if (activeBehavior == AIComponent.Behavior.WANDER) {
                steering.maxLinearSpeed = 30f; // Adjusted patrol speed
                if (steering.behavior == null || !(steering.behavior instanceof com.badlogic.gdx.ai.steer.behaviors.Wander)) {
                    steering.behavior = new com.badlogic.gdx.ai.steer.behaviors.Wander<>(steering)
                        .setWanderRadius(40f)
                        .setWanderOffset(80f)
                        .setWanderOrientation(0f)
                        .setWanderRate(0.8f); // More frequent changes to prevent standing still
                }
            } else if (activeBehavior == AIComponent.Behavior.STATIONARY) {
                steering.behavior = null;
                v.vx *= 0.5f;
                v.vy *= 0.5f;
            } else {
                steering.behavior = null;
                v.vx *= 0.9f;
                v.vy *= 0.9f;
            }

            // Common logic for active units (Chasing or Wandering or Stationary in range)
            if (steering.behavior != null || (ai.behavior == AIComponent.Behavior.STATIONARY && dist < 500f)) {
                // Manual separation: apply force away from nearby entities
                for (Entity other : allEntities) {
                    if (other.equals(entity)) continue;
                    
                    if (entityManager.hasComponent(other, AmmoPickupComponent.class) || 
                        entityManager.hasComponent(other, HealthPickupComponent.class) ||
                        entityManager.hasComponent(other, ProjectileComponent.class)) continue;

                    TransformComponent ot = entityManager.getComponent(other, TransformComponent.class);
                    ColliderComponent oc = entityManager.getComponent(other, ColliderComponent.class);
                    ColliderComponent mc = entityManager.getComponent(entity, ColliderComponent.class);
                    
                    float d = Vector2.dst(t.x, t.y, ot.x, ot.y);
                    float minClearance = (mc != null && oc != null) ? (mc.radius + oc.radius + 5f) : 60f;
                    
                    if (d < minClearance && d > 0.001f) {
                        Vector2 push = new Vector2(t.x - ot.x, t.y - ot.y).nor().scl(200f * deltaTime / d);
                        v.vx += push.x;
                        v.vy += push.y;
                    }
                }
                
                // Rotation
                if (Math.abs(v.vx) > 1f || Math.abs(v.vy) > 1f) {
                    t.rotation = (float) Math.toDegrees(Math.atan2(v.vy, v.vx));
                } else {
                    t.rotation = (float) Math.toDegrees(Math.atan2(playerTrans.y - t.y, playerTrans.x - t.x));
                }
            }

        }
    }

    // Inner class for simple target location
    private static class SimpleLocation implements com.badlogic.gdx.ai.utils.Location<Vector2> {
        private final Vector2 pos = new Vector2();
        public SimpleLocation(float x, float y) { pos.set(x, y); }
        public void set(float x, float y) { pos.set(x, y); }
        @Override public Vector2 getPosition() { return pos; }
        @Override public float getOrientation() { return 0; }
        @Override public void setOrientation(float orientation) {}
        @Override public float vectorToAngle(Vector2 vector) { return 0; }
        @Override public Vector2 angleToVector(Vector2 outVector, float angle) { return outVector; }
        @Override public com.badlogic.gdx.ai.utils.Location<Vector2> newLocation() { return null; }
    }
}
