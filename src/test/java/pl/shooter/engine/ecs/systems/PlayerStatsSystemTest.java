package pl.shooter.engine.ecs.systems;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.PlayerStatsComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.ShootEvent;
import pl.shooter.events.HitEvent;

import static org.junit.jupiter.api.Assertions.*;

class PlayerStatsSystemTest {
    private EntityManager entityManager;
    private EventBus eventBus;
    private Entity player;
    private PlayerStatsComponent stats;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
        eventBus = new EventBus();
        new PlayerStatsSystem(entityManager, eventBus);

        player = entityManager.createEntity();
        entityManager.addComponent(player, new PlayerComponent());
        entityManager.addComponent(player, new TransformComponent(0, 0));
        stats = new PlayerStatsComponent();
        entityManager.addComponent(player, stats);
    }

    private Entity createEnemy() {
        Entity enemy = entityManager.createEntity();
        entityManager.addComponent(enemy, new AIComponent());
        entityManager.addComponent(enemy, new HealthComponent());
        return enemy;
    }

    @Test
    void playerShotIncrementsShotsFired() {
        eventBus.publish(new ShootEvent(player, 1, 1));
        eventBus.publish(new ShootEvent(player, 1, 1));
        assertEquals(2, stats.shotsFired);
    }

    @Test
    void enemyShotDoesNotAffectPlayerStats() {
        Entity enemy = createEnemy();
        eventBus.publish(new ShootEvent(enemy, 0, 0));
        assertEquals(0, stats.shotsFired);
    }

    @Test
    void hitOnEnemyCountsAsAccurateShot() {
        Entity enemy = createEnemy();
        eventBus.publish(new ShootEvent(player, 1, 1));
        eventBus.publish(new HitEvent(enemy, player.getId(), 10));

        assertEquals(1, stats.shotsFired);
        assertEquals(1, stats.shotsHit);
        assertEquals(1.0f, stats.getAccuracy(), 0.001f);
    }

    @Test
    void shotsHitNeverExceedShotsFired() {
        Entity enemy = createEnemy();
        eventBus.publish(new ShootEvent(player, 1, 1));
        // A single shotgun blast hitting multiple targets still counts as one hit.
        eventBus.publish(new HitEvent(enemy, player.getId(), 10));
        eventBus.publish(new HitEvent(enemy, player.getId(), 10));

        assertEquals(1, stats.shotsHit);
        assertEquals(1.0f, stats.getAccuracy(), 0.001f);
    }

    @Test
    void accuracyReflectsMissedShots() {
        Entity enemy = createEnemy();
        eventBus.publish(new ShootEvent(player, 1, 1));
        eventBus.publish(new ShootEvent(player, 1, 1));
        eventBus.publish(new ShootEvent(player, 1, 1));
        eventBus.publish(new ShootEvent(player, 1, 1));
        eventBus.publish(new HitEvent(enemy, player.getId(), 10));

        assertEquals(4, stats.shotsFired);
        assertEquals(1, stats.shotsHit);
        assertEquals(0.25f, stats.getAccuracy(), 0.001f);
    }

    @Test
    void hitByEnemyDoesNotCountForPlayer() {
        Entity enemy = createEnemy();
        eventBus.publish(new ShootEvent(player, 1, 1));
        eventBus.publish(new HitEvent(player, enemy.getId(), 10));

        assertEquals(0, stats.shotsHit);
    }

    @Test
    void playerDeathIncrementsDeaths() {
        eventBus.publish(new DeathEvent(player, -1));
        eventBus.publish(new DeathEvent(player, -1));
        assertEquals(2, stats.deaths);
    }

    @Test
    void enemyKilledByPlayerIncrementsKills() {
        Entity enemy = createEnemy();
        eventBus.publish(new DeathEvent(enemy, player.getId()));
        assertEquals(1, stats.kills);
        assertEquals(0, stats.deaths);
    }

    @Test
    void enemyKilledByNonPlayerDoesNotCount() {
        Entity enemy = createEnemy();
        Entity other = createEnemy();
        eventBus.publish(new DeathEvent(enemy, other.getId()));
        assertEquals(0, stats.kills);
    }

    @Test
    void accuracyIsZeroWithoutShots() {
        assertEquals(0f, stats.getAccuracy(), 0.001f);
    }
}
