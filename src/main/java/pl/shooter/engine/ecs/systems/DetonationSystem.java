package pl.shooter.engine.ecs.systems;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.DamageRequest;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.ProjectileComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.events.DetonationEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.input.GameAction;
import pl.shooter.engine.input.InputMapper;
import pl.shooter.engine.logging.EngineLoggers;

/**
 * Handles remote detonation of placed explosives (C4, remote charges).
 * Listens for DETONATE input and destroys all remote-detonatable projectiles.
 * Also handles area-of-effect damage from explosions.
 */
public class DetonationSystem extends GameSystem {
    private static final Logger logger = EngineLoggers.ENGINE;
    private final InputMapper inputMapper;
    private final EventBus eventBus;
    private final float BLAST_RADIUS = 150.0f; // Radius of explosive damage in pixels
    private final float DAMAGE_FALLOFF = 0.5f;  // Damage reduction at edge of blast radius

    public DetonationSystem(EntityManager entityManager, InputMapper inputMapper, EventBus eventBus) {
        super(entityManager);
        this.inputMapper = inputMapper;
        this.eventBus = eventBus;
        
        // Subscribe to detonation events for explosive damage
        eventBus.subscribe(DetonationEvent.class, this::handleDetonation);
    }

    @Override
    public void update(float deltaTime) {
        // Check for detonation input
        if (inputMapper.isJustPressed(GameAction.DETONATE)) {
            detonateRemoteCharges();
        }
    }

    /**
     * Finds all projectiles with remote detonation capability and triggers them.
     */
    private void detonateRemoteCharges() {
        List<Entity> projectiles = entityManager.getEntitiesWithComponents(ProjectileComponent.class);
        List<Entity> toDetonate = new ArrayList<>();

        for (Entity entity : projectiles) {
            ProjectileComponent projectile = entityManager.getComponent(entity, ProjectileComponent.class);
            
            // Check if this projectile can be remotely detonated
            if (projectile.tags.contains("remote") || projectile.tags.contains("c4")) {
                toDetonate.add(entity);
            }
        }

        // Detonate all found charges
        for (Entity entity : toDetonate) {
            TransformComponent transform = entityManager.getComponent(entity, TransformComponent.class);
            ProjectileComponent projectile = entityManager.getComponent(entity, ProjectileComponent.class);
            
            if (transform != null) {
                // Emit detonation event for sound/visual effects
                eventBus.publish(new DetonationEvent(
                    transform.x,
                    transform.y,
                    projectile.damage,
                    projectile.ownerId
                ));
                
                logger.debug("Detonating remote charge at ({}, {}) with damage {}", 
                    transform.x, transform.y, projectile.damage);
            }
            
            // Remove the charge entity
            entityManager.removeEntity(entity);
        }

        if (!toDetonate.isEmpty()) {
            logger.info("Detonated {} remote charges", toDetonate.size());
        }
    }

    /**
     * Handles explosive damage from detonation events (C4, grenades, etc.).
     * Applies area-of-effect damage to all entities within blast radius.
     */
    private void handleDetonation(DetonationEvent event) {
        // Find all entities that can take damage
        List<Entity> potentialTargets = entityManager.getEntitiesWithComponents(
            HealthComponent.class, 
            TransformComponent.class
        );
        
        for (Entity target : potentialTargets) {
            HealthComponent health = entityManager.getComponent(target, HealthComponent.class);
            TransformComponent transform = entityManager.getComponent(target, TransformComponent.class);
            
            if (health == null || transform == null || health.isDead) {
                continue;
            }
            
            // Calculate distance from explosion center
            float dx = transform.x - event.x;
            float dy = transform.y - event.y;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);
            
            // Check if target is within blast radius
            if (distance <= BLAST_RADIUS) {
                // Calculate damage based on distance (closer = more damage)
                float distanceFactor = 1.0f - (distance / BLAST_RADIUS);
                float falloffDamage = event.damage * (DAMAGE_FALLOFF + (1.0f - DAMAGE_FALLOFF) * distanceFactor);
                
                // Apply damage
                DamageRequest request = new DamageRequest();
                request.damage = (int) falloffDamage;
                request.attackerId = event.ownerId;
                request.weaponId = "explosive";
                
                // Calculate knockback direction (away from explosion)
                if (distance > 0) {
                    float knockbackForce = 300.0f * distanceFactor;
                    request.knockbackX = (dx / distance) * knockbackForce;
                    request.knockbackY = (dy / distance) * knockbackForce;
                }
                
                entityManager.addComponent(target, request);
            }
        }
    }
}
