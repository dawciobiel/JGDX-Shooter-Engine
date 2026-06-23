package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.DestructibleComponent;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.PlayerStatsComponent;
import pl.shooter.engine.ecs.components.ProjectileComponent;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.ShootEvent;
import pl.shooter.events.HitEvent;

/**
 * Aggregates basic player progression stats (kills, deaths and accuracy) by
 * listening to combat events and storing the result on the player's
 * {@link PlayerStatsComponent}.
 *
 * <ul>
 *     <li>{@code kills} — incremented when a non-player target dies to the player.</li>
 *     <li>{@code deaths} — incremented when the player entity dies.</li>
 *     <li>{@code shotsFired} — incremented once per player trigger pull.</li>
 *     <li>{@code shotsHit} — incremented when a player shot connects, bounded by
 *         {@code shotsFired} so accuracy never exceeds 100%.</li>
 * </ul>
 */
public class PlayerStatsSystem extends GameSystem {

    public PlayerStatsSystem(EntityManager entityManager, EventBus eventBus) {
        super(entityManager);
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
        if (stats != null) stats.shotsFired++;
    }

    private void onHit(HitEvent event) {
        Entity attacker = entityManager.getEntityById(event.attackerId);
        PlayerStatsComponent stats = playerStats(attacker);
        if (stats == null) return;

        Entity victim = event.victim;
        if (victim == null || isPlayer(victim)) return;
        if (!entityManager.hasComponent(victim, HealthComponent.class)) return;

        if (stats.shotsHit < stats.shotsFired) {
            stats.shotsHit++;
        }
    }

    private void onDeath(DeathEvent event) {
        Entity victim = event.victim;
        if (victim == null) return;

        PlayerStatsComponent victimStats = playerStats(victim);
        if (victimStats != null) {
            victimStats.deaths++;
            return;
        }

        // Victim is not the player; credit a kill if the player killed a unit.
        if (isProp(victim)) return;
        PlayerStatsComponent killerStats = playerStats(entityManager.getEntityById(event.attackerId));
        if (killerStats != null) killerStats.kills++;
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
}
