package pl.shooter.engine.ecs.systems;

import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;

import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.EntityRole;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.AnimationComponent;
import pl.shooter.engine.ecs.components.ColliderComponent;
import pl.shooter.engine.ecs.components.DamageRequest;
import pl.shooter.engine.ecs.components.DestructibleComponent;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.IntentComponent;
import pl.shooter.engine.ecs.components.LootDropComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.ProjectileComponent;
import pl.shooter.engine.ecs.components.RendererComponent;
import pl.shooter.engine.ecs.components.ScoreComponent;
import pl.shooter.engine.ecs.components.ScoreValueComponent;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.DetonationEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.ScoreEvent;
import pl.shooter.engine.events.HitEvent;

/**
 * Handles health reduction, death, scoring, item drops, and corpse/blood system.
 */
public class DamageSystem extends GameSystem {
    public static final int FATAL_DAMAGE = -1;
    public static final float INDESTRUCTIBLE_HEALTH = 1000000f;

    private final EntityFactory factory;
    private final EventBus eventBus;
    private final GameplayConfig config;
    private final ConfigService configService;

    public DamageSystem(EntityManager entityManager, EventBus eventBus, EntityFactory factory, GameplayConfig config, ConfigService configService) {
        super(entityManager);
        this.eventBus = eventBus;
        this.factory = factory;
        this.config = config;
        this.configService = configService;
    }

    @Override
    public void update(float deltaTime) {
        List<Entity> victims = entityManager.getEntitiesWithComponents(DamageRequest.class);
        
        for (Entity victim : victims) {
            HealthComponent health = entityManager.getComponent(victim, HealthComponent.class);
            DamageRequest request = entityManager.getComponent(victim, DamageRequest.class);
            
            if (health != null && !health.isDead) {
                if (!isInvincible(victim)) {
                    // Trigger spark effect for projectiles (subtle sparks on hit, regardless of blood)
                    if (entityManager.hasComponent(victim, ProjectileComponent.class)) {
                        TransformComponent t = entityManager.getComponent(victim, TransformComponent.class);
                        if (t != null) factory.createSpark(t.x, t.y);
                    }

                    // Handle instant kill (damage < 0) or regular damage
                    if (request.damage < 0) {
                        // For projectiles, kill them visually immediately
                        if (entityManager.hasComponent(victim, ProjectileComponent.class)) {
                            entityManager.removeComponent(victim, RendererComponent.class);
                            entityManager.removeComponent(victim, AnimationComponent.class);
                        }
                        health.hp = 0;
                        onEntityDeath(victim, request.attackerId);
                    } else if (!health.isIndestructible) {
                        health.hp -= request.damage;
                        health.hitFlashTimer = 0.15f; // Flash for 150ms

                        // Publish HitEvent to trigger sound/effects
                        eventBus.publish(new HitEvent(victim, request.attackerId, request.damage, request.weaponId));
                        
                        // Spawn damage indicator and blood if applicable
                        TransformComponent vtPos = entityManager.getComponent(victim, TransformComponent.class);
                        if (vtPos != null) {
                            if (health.hasBlood) {
                                factory.createExplosion(vtPos.x, vtPos.y, health.bloodColor);
                                factory.createBloodDecal(vtPos.x, vtPos.y, health.bloodColor, health.bloodSize * 0.5f, health.bloodDecalDuration);
                            }
                                
                            if (config.showDamageNumbers && health.damageNumberCooldown <= 0) {
                                Color dmgColor = Color.WHITE;
                                float damagePercent = (float) request.damage / health.maxHp;
                                
                                if (health.hp <= 0) dmgColor = Color.RED;
                                else if (damagePercent > 0.5f) dmgColor = Color.YELLOW;
                                
                                factory.createDamageIndicator(vtPos.x, vtPos.y, (int)request.damage, dmgColor);
                                health.damageNumberCooldown = config.damageNumberCooldown;
                            }
                        }

                        // Apply knockback if victim is alive and has velocity
                        VelocityComponent v = entityManager.getComponent(victim, VelocityComponent.class);
                        if (v != null && health.hp > 0) {
                            v.vx = request.knockbackX;
                            v.vy = request.knockbackY;
                            v.stunTimer = 0.25f; // Short stun to show impact
                        }

                        if (health.hp <= 0) {
                            onEntityDeath(victim, request.attackerId);
                        }
                    }
                }
            }
            entityManager.removeComponent(victim, DamageRequest.class);
        }

        // Update health-related timers (corpses and hit-flashes)
        List<Entity> healthEntities = entityManager.getEntitiesWithComponents(HealthComponent.class);
        for (Entity entity : healthEntities) {
            HealthComponent h = entityManager.getComponent(entity, HealthComponent.class);
            
            // 1. hitFlash decrement
            if (h.hitFlashTimer > 0) {
                h.hitFlashTimer -= deltaTime;
            }

            // 2. damage number cooldown decrement
            if (h.damageNumberCooldown > 0) {
                h.damageNumberCooldown -= deltaTime;
            }

            // 3. corpse removal logic
            if (h.isDead && !h.corpseStayPermanent) {
                h.deathTimer += deltaTime;
                if (h.deathTimer >= h.corpseDuration) {
                    entityManager.removeEntity(entity);
                }
            }
        }
    }

    private boolean isDead(Entity entity) {
        if (entity == null) return false;
        HealthComponent health = entityManager.getComponent(entity, HealthComponent.class);
        return health != null && health.isDead;
    }

    private boolean isInvincible(Entity entity) {
        if (configService != null && configService.getEngineConfig().debug.invinciblePlayer) {
            if (entityManager.hasComponent(entity, PlayerComponent.class)) return true;
        }
        PlayerComponent pc = entityManager.getComponent(entity, PlayerComponent.class);
        return pc != null && pc.invincible;
    }

    private void onEntityDeath(Entity victim, int attackerId) {
        TransformComponent trans = entityManager.getComponent(victim, TransformComponent.class);
        float x = (trans != null) ? trans.x : 0;
        float y = (trans != null) ? trans.y : 0;

        boolean isDestructible = entityManager.hasComponent(victim, DestructibleComponent.class) || entityManager.hasComponent(victim, ProjectileComponent.class);
        boolean isVictimPlayer = entityManager.hasComponent(victim, PlayerComponent.class);
        
        Entity attacker = entityManager.getEntityById(attackerId);
        boolean isAttackerPlayer = attacker != null && entityManager.hasComponent(attacker, PlayerComponent.class);

        HealthComponent health = entityManager.getComponent(victim, HealthComponent.class);
        if (health != null) {
            health.isDead = true;
            if (health.hasBlood && trans != null) {
                factory.createBloodDecal(trans.x, trans.y, health.bloodColor, health.bloodSize, health.bloodDecalDuration);
            }
        }

        // Trigger death animation
        AnimationComponent anim = entityManager.getComponent(victim, AnimationComponent.class);
        if (anim != null) {
            anim.currentState = AnimationComponent.State.DIE;
            anim.stateTime = 0;
        }

        // Notify systems about death (e.g., SoundSystem)
        eventBus.publish(new DeathEvent(victim, attackerId));

        // Taunt animation for the attacker. Whether a taunt *sound* is earned is TauntSystem's call —
        // publishing TauntEvent here fired one on every single death, which drowned everything else.
        if (attacker != null) {
            AnimationComponent attackerAnim = entityManager.getComponent(attacker, AnimationComponent.class);
            if (attackerAnim != null) {
                attackerAnim.currentState = AnimationComponent.State.TAUNT;
                attackerAnim.stateTime = 0;
            }
        }

        VelocityComponent v = entityManager.getComponent(victim, VelocityComponent.class);
        if (v != null) { v.vx = 0; v.vy = 0; }
        
        if (isDestructible) {
            // Trigger explosion for all destructible deaths to mask immediate removal
            factory.createExplosion(x, y, isVictimPlayer ? Color.RED : new Color(0.4f, 0.2f, 0.1f, 1f));
            entityManager.removeEntity(victim);
            return;
        }

        if (isVictimPlayer) {
            factory.createExplosion(x, y, Color.RED);
        } else {
            if (isAttackerPlayer && !isDead(attacker)) {
                List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, ScoreComponent.class);
                if (!players.isEmpty()) {
                    Entity player = players.get(0);
                    ScoreComponent score = entityManager.getComponent(player, ScoreComponent.class);
                    ScoreValueComponent bounty = entityManager.getComponent(victim, ScoreValueComponent.class);
                    int killScore = (bounty != null) ? bounty.value : config.defaultKillScore;
                    score.score += killScore;
                    score.kills += 1;
                    eventBus.publish(new ScoreEvent(killScore));
                    if (config.showScorePopup) {
                        factory.createScorePopup(x, y, killScore, new Color(0.3f, 0.6f, 1f, 1f));
                    }
                }
                spawnEnemyLoot(victim, attacker, x, y);
            }

            entityManager.removeComponent(victim, AIComponent.class);
            entityManager.removeComponent(victim, ColliderComponent.class);
            entityManager.removeComponent(victim, VelocityComponent.class);
            entityManager.removeComponent(victim, SteeringComponent.class);
            entityManager.removeComponent(victim, IntentComponent.class);
        }
    }

    /**
     * Spawns loot when the player kills a unit. A {@link LootDropComponent} on the victim takes
     * precedence (drop its prefab with its chance); otherwise the default path drops ammo matching
     * the weapon the player killed with, resolved via {@code GameplayConfig.ammoPickups} and gated
     * by {@code enemyDropChance}. Weapons whose ammo has no configured pickup drop nothing.
     */
    private void spawnEnemyLoot(Entity victim, Entity killer, float x, float y) {
        if (!config.enemyLootDrop) return;

        // Per-unit override (Option 4).
        LootDropComponent drop = entityManager.getComponent(victim, LootDropComponent.class);
        if (drop != null && drop.prefab != null) {
            if (MathUtils.random() < drop.chance) {
                factory.instantiate(EntityRole.PICKUP, drop.prefab, x, y);
            }
            return;
        }

        // Health drop (chance-based, checked before ammo so a kill yields at most one pickup).
        if (config.healthPickup != null && !config.healthPickup.isEmpty()
                && MathUtils.random() < config.healthDropChance) {
            factory.instantiate(EntityRole.PICKUP, config.healthPickup, x, y);
            return;
        }

        // Default (Option 3): ammo matching the killing weapon.
        WeaponComponent weapon = entityManager.getComponent(killer, WeaponComponent.class);
        if (weapon == null || weapon.ammoId == null) return;
        String pickupPrefab = config.ammoPickups.get(weapon.ammoId);
        if (pickupPrefab == null) return;
        if (MathUtils.random() < config.enemyDropChance) {
            factory.instantiate(EntityRole.PICKUP, pickupPrefab, x, y);
        }
    }

    /**
     * Handles explosive damage from detonation events (C4, grenades, etc.).
     * Applies area-of-effect damage to all entities within blast radius.
     */
    private void handleDetonation(DetonationEvent event) {
        final float BLAST_RADIUS = 150.0f; // Radius of explosive damage in pixels
        final float DAMAGE_FALLOFF = 0.5f;  // Damage reduction at edge of blast radius
        
        // Create visual explosion effect
        factory.createExplosion(event.x, event.y, Color.ORANGE);
        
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
