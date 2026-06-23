package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.ScoreComponent;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.ShootEvent;
import pl.shooter.events.HitEvent;

/**
 * Aggregates basic player progression stats (deaths and accuracy) by listening
 * to combat events and storing the result on the player's {@link ScoreComponent}.
 *
 * <p>Kills are counted by {@link DamageSystem} when an enemy dies to the player;
 * this system complements that with:
 * <ul>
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
        if (!isPlayer(event.shooter)) return;
        ScoreComponent stats = entityManager.getComponent(event.shooter, ScoreComponent.class);
        if (stats != null) stats.shotsFired++;
    }

    private void onHit(HitEvent event) {
        Entity attacker = entityManager.getEntityById(event.attackerId);
        if (!isPlayer(attacker)) return;

        Entity victim = event.victim;
        if (victim == null || isPlayer(victim)) return;
        if (!entityManager.hasComponent(victim, HealthComponent.class)) return;

        ScoreComponent stats = entityManager.getComponent(attacker, ScoreComponent.class);
        if (stats != null && stats.shotsHit < stats.shotsFired) {
            stats.shotsHit++;
        }
    }

    private void onDeath(DeathEvent event) {
        Entity victim = event.victim;
        if (!isPlayer(victim)) return;
        ScoreComponent stats = entityManager.getComponent(victim, ScoreComponent.class);
        if (stats != null) stats.deaths++;
    }

    private boolean isPlayer(Entity entity) {
        return entity != null && entityManager.hasComponent(entity, PlayerComponent.class);
    }
}
