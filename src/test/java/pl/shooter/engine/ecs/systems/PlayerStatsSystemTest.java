package pl.shooter.engine.ecs.systems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.PlayerStatsComponent;
import pl.shooter.engine.ecs.components.ScoreComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.ShootEvent;
import pl.shooter.engine.events.HitEvent;

class PlayerStatsSystemTest {
    private EntityManager entityManager;
    private EventBus eventBus;
    private Entity player;
    private PlayerStatsComponent stats;
    private GameplayConfig gameplayConfig;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
        eventBus = new EventBus();
        ConfigService configService = mock(ConfigService.class);
        EngineConfig engineConfig = new EngineConfig();
        engineConfig.debug.showPlayerStats = false;
        gameplayConfig = new GameplayConfig();
        when(configService.getEngineConfig()).thenReturn(engineConfig);
        when(configService.getGameplayConfig()).thenReturn(gameplayConfig);
        new PlayerStatsSystem(entityManager, eventBus, configService);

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
        eventBus.publish(new ShootEvent(player, 1, 1, "pistol"));
        eventBus.publish(new ShootEvent(player, 1, 1, "pistol"));
        assertEquals(2, stats.getShotsFired());
    }

    @Test
    void enemyShotDoesNotAffectPlayerStats() {
        Entity enemy = createEnemy();
        eventBus.publish(new ShootEvent(enemy, 0, 0, "enemy_gun"));
        assertEquals(0, stats.getShotsFired());
    }

    @Test
    void hitOnEnemyCountsAsAccurateShot() {
        Entity enemy = createEnemy();
        eventBus.publish(new ShootEvent(player, 1, 1, "pistol"));
        eventBus.publish(new HitEvent(enemy, player.getId(), 10, "pistol"));

        assertEquals(1, stats.getShotsFired());
        assertEquals(1, stats.getShotsHit());
        assertEquals(1.0f, stats.getAccuracy(), 0.001f);
    }

    @Test
    void shotsHitNeverExceedShotsFired() {
        Entity enemy = createEnemy();
        eventBus.publish(new ShootEvent(player, 1, 1, "shotgun"));
        // A single shotgun blast hitting multiple targets still counts as one hit.
        eventBus.publish(new HitEvent(enemy, player.getId(), 10, "shotgun"));
        eventBus.publish(new HitEvent(enemy, player.getId(), 10, "shotgun"));

        assertEquals(1, stats.getShotsHit());
        assertEquals(1.0f, stats.getAccuracy(), 0.001f);
    }

    @Test
    void accuracyReflectsMissedShots() {
        Entity enemy = createEnemy();
        eventBus.publish(new ShootEvent(player, 1, 1, "rifle"));
        eventBus.publish(new ShootEvent(player, 1, 1, "rifle"));
        eventBus.publish(new ShootEvent(player, 1, 1, "rifle"));
        eventBus.publish(new ShootEvent(player, 1, 1, "rifle"));
        eventBus.publish(new HitEvent(enemy, player.getId(), 10, "rifle"));

        assertEquals(4, stats.getShotsFired());
        assertEquals(1, stats.getShotsHit());
        assertEquals(0.25f, stats.getAccuracy(), 0.001f);
    }

    @Test
    void hitByEnemyDoesNotCountForPlayer() {
        Entity enemy = createEnemy();
        eventBus.publish(new ShootEvent(player, 1, 1, "pistol"));
        eventBus.publish(new HitEvent(player, enemy.getId(), 10, "enemy_gun"));

        assertEquals(0, stats.getShotsHit());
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
        assertEquals(1, stats.getKills());
        assertEquals(0, stats.deaths);
    }

    @Test
    void enemyKilledByNonPlayerDoesNotCount() {
        Entity enemy = createEnemy();
        Entity other = createEnemy();
        eventBus.publish(new DeathEvent(enemy, other.getId()));
        assertEquals(0, stats.getKills());
    }

    @Test
    void accuracyIsZeroWithoutShots() {
        assertEquals(0f, stats.getAccuracy(), 0.001f);
    }

    @Test
    void hitOnEnemyAwardsScoreWhenEnabled() {
        // scoreOnHit defaults to true.
        Entity enemy = createEnemy();
        ScoreComponent score = new ScoreComponent();
        entityManager.addComponent(player, score);

        eventBus.publish(new HitEvent(enemy, player.getId(), 10, "pistol"));

        assertEquals(gameplayConfig.hitScore, score.score);
    }

    @Test
    void hitDoesNotAwardScoreWhenDisabled() {
        gameplayConfig.scoreOnHit = false;
        Entity enemy = createEnemy();
        ScoreComponent score = new ScoreComponent();
        entityManager.addComponent(player, score);

        eventBus.publish(new HitEvent(enemy, player.getId(), 10, "pistol"));

        assertEquals(0, score.score);
    }

    @Test
    void hitOnNonEnemyDoesNotAwardScore() {
        // A damageable non-enemy (has Health, no AIComponent) must not score, even with scoreOnHit on.
        Entity prop = entityManager.createEntity();
        entityManager.addComponent(prop, new HealthComponent());
        ScoreComponent score = new ScoreComponent();
        entityManager.addComponent(player, score);

        eventBus.publish(new HitEvent(prop, player.getId(), 10, "pistol"));

        assertEquals(0, score.score);
    }
}
