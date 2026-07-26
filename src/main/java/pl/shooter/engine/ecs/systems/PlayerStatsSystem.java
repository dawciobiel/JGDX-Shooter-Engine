package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.DestructibleComponent;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.PlayerStatsComponent;
import pl.shooter.engine.ecs.components.ProjectileComponent;
import pl.shooter.engine.ecs.components.ScoreComponent;
import pl.shooter.engine.ecs.components.WeaponStats;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.ShootEvent;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.events.HitEvent;

/**
 * Aggregates player progression stats (kills, deaths and accuracy) per weapon
 * and globally by listening to combat events and storing the result on the player's
 * {@link PlayerStatsComponent}.
 *
 * <ul>
 *     <li>{@code kills} — incremented when a non-player target dies to the player (tracked per weapon).</li>
 *     <li>{@code deaths} — incremented when the player entity dies (global, not per weapon).</li>
 *     <li>{@code shotsFired} — incremented once per player trigger pull (tracked per weapon).</li>
 *     <li>{@code shotsHit} — incremented when a player shot connects, bounded by
 *         {@code shotsFired} so accuracy never exceeds 100% (tracked per weapon).</li>
 * </ul>
 */
public class PlayerStatsSystem extends GameSystem {
    private static final org.slf4j.Logger logger = EngineLoggers.ECS;
    private final ConfigService configService;

    public PlayerStatsSystem(EntityManager entityManager, EventBus eventBus, ConfigService configService) {
        super(entityManager);
        this.configService = configService;
        eventBus.subscribe(ShootEvent.class, this::onShoot);
        eventBus.subscribe(HitEvent.class, this::onHit);
        eventBus.subscribe(DeathEvent.class, this::onDeath);
    }

    @Override
    public void update(float deltaTime) {
        // Purely event-driven; nothing to do per frame.
    }

    private void onShoot(ShootEvent event) {
        PlayerStatsComponent stats = playerStats(event.shooter);
        if (stats == null || event.weaponId == null) return;
        
        stats.getWeaponStats(event.weaponId).shotsFired++;
    }

    private void onHit(HitEvent event) {
        Entity attacker = entityManager.getEntityById(event.attackerId);
        PlayerStatsComponent stats = playerStats(attacker);
        if (stats == null || event.weaponId == null) return;

        Entity victim = event.victim;
        if (victim == null || isPlayer(victim)) return;
        if (!entityManager.hasComponent(victim, HealthComponent.class)) return;

        WeaponStats weaponStats = stats.getWeaponStats(event.weaponId);
        if (weaponStats.shotsHit < weaponStats.shotsFired) {
            weaponStats.shotsHit++;
        }

        // Optional score for landing a hit on an ENEMY (opt-in, game-specific — GameplayConfig.scoreOnHit).
        // Restricted to enemies (AIComponent) so hitting destructible props/NPCs with health never scores.
        GameplayConfig gameplay = (configService != null) ? configService.getGameplayConfig() : null;
        if (gameplay != null && gameplay.scoreOnHit
                && entityManager.hasComponent(victim, AIComponent.class)) {
            ScoreComponent score = entityManager.getComponent(attacker, ScoreComponent.class);
            if (score != null) {
                score.score += gameplay.hitScore;
            }
        }
    }

    private void onDeath(DeathEvent event) {
        Entity victim = event.victim;
        if (victim == null) return;

        PlayerStatsComponent victimStats = playerStats(victim);
        if (victimStats != null) {
            victimStats.deaths++;
            logDebugStats(victimStats);
            return;
        }

        // Victim is not the player; credit a kill if the player killed a unit.
        if (isProp(victim)) return;
        
        Entity attacker = entityManager.getEntityById(event.attackerId);
        PlayerStatsComponent killerStats = playerStats(attacker);
        if (killerStats == null) return;

        // Don't credit kills to a dead player — in-flight projectiles keep landing after death.
        if (isDead(attacker)) return;

        // For kills, we need to track which weapon was used.
        // Since DeathEvent doesn't have weaponId, we'll track kills globally for now
        // and can be enhanced later if needed.
        killerStats.kills++;
        logDebugStats(killerStats);
    }

    private void logDebugStats(PlayerStatsComponent stats) {
        if (configService != null && configService.getEngineConfig().debug.showPlayerStats) {
            logger.debug("Player Stats - Kills: {}, Deaths: {}, Shots Fired: {}, Shots Hit: {}, Accuracy: {}%",
                stats.getKills(),
                stats.deaths,
                stats.getShotsFired(),
                stats.getShotsHit(),
                Math.round(stats.getAccuracy() * 100f));
            
            // Log per-weapon stats
            for (java.util.Map.Entry<String, WeaponStats> entry : stats.weaponStats.entrySet()) {
                WeaponStats ws = entry.getValue();
                logger.debug("  Weapon '{}' - Kills: {}, Shots: {}, Hits: {}, Accuracy: {}%",
                    entry.getKey(),
                    ws.kills,
                    ws.shotsFired,
                    ws.shotsHit,
                    Math.round(ws.getAccuracy() * 100f));
            }
        }
    }

    private PlayerStatsComponent playerStats(Entity entity) {
        if (!isPlayer(entity)) return null;
        return entityManager.getComponent(entity, PlayerStatsComponent.class);
    }

    private boolean isPlayer(Entity entity) {
        return entity != null && entityManager.hasComponent(entity, PlayerComponent.class);
    }

    private boolean isProp(Entity entity) {
        return entityManager.hasComponent(entity, ProjectileComponent.class)
                || entityManager.hasComponent(entity, DestructibleComponent.class);
    }

    private boolean isDead(Entity entity) {
        if (entity == null) return false;
        HealthComponent health = entityManager.getComponent(entity, HealthComponent.class);
        return health != null && health.isDead;
    }
}
