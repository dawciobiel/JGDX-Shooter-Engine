package pl.shooter.engine.ecs.systems;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.ColliderComponent;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.TriggerComponent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.MapCompletedEvent;
import pl.shooter.engine.events.TriggerEvent;
import pl.shooter.engine.world.MapCompletionConfig;
import pl.shooter.engine.world.MapCompletionConfig.Condition;
import pl.shooter.engine.world.MapCompletionConfig.ConditionType;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class MapCompletionSystemTest {
    private EntityManager entityManager;
    private EventBus eventBus;
    private MapCompletionConfig config;
    private MapCompletionSystem system;
    private Entity player;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
        eventBus = new EventBus();
        config = new MapCompletionConfig();
        config.exitZoneId = "exit_01";
    }

    private void initSystem() {
        system = new MapCompletionSystem(entityManager, eventBus, config);
    }

    private Entity createPlayer() {
        player = entityManager.createEntity();
        entityManager.addComponent(player, new PlayerComponent());
        entityManager.addComponent(player, new TransformComponent());
        entityManager.addComponent(player, new ColliderComponent());
        return player;
    }

    private Entity createEnemy(int hp) {
        Entity enemy = entityManager.createEntity();
        entityManager.addComponent(enemy, new AIComponent());
        HealthComponent h = new HealthComponent();
        h.hp = hp;
        entityManager.addComponent(enemy, h);
        return enemy;
    }

    private void enterExitZone() {
        eventBus.publish(new TriggerEvent(
                player, TriggerEvent.Type.EXIT_ZONE, "exit_01", TriggerEvent.State.ENTER));
    }

    private void leaveExitZone() {
        eventBus.publish(new TriggerEvent(
                player, TriggerEvent.Type.EXIT_ZONE, "exit_01", TriggerEvent.State.EXIT));
    }

    // --- KILL_ALL_ENEMIES tests ---

    @Test
    void killAllEnemies_noEnemies_conditionMet() {
        Condition cond = new Condition(ConditionType.KILL_ALL_ENEMIES);
        config.conditions = List.of(cond);
        config.nextMap = "level_02";
        createPlayer();
        initSystem();

        AtomicReference<MapCompletedEvent> fired = new AtomicReference<>();
        eventBus.subscribe(MapCompletedEvent.class, fired::set);

        enterExitZone();
        system.update(0.016f);

        assertNotNull(fired.get());
        assertEquals("level_02", fired.get().nextMap);
    }

    @Test
    void killAllEnemies_enemyAlive_conditionNotMet() {
        Condition cond = new Condition(ConditionType.KILL_ALL_ENEMIES);
        config.conditions = List.of(cond);
        config.nextMap = "level_02";
        createPlayer();
        createEnemy(50);
        initSystem();

        AtomicReference<MapCompletedEvent> fired = new AtomicReference<>();
        eventBus.subscribe(MapCompletedEvent.class, fired::set);

        enterExitZone();
        system.update(0.016f);

        assertNull(fired.get(), "Should not complete when enemy is alive");
    }

    @Test
    void killAllEnemies_enemyDead_conditionMet() {
        Condition cond = new Condition(ConditionType.KILL_ALL_ENEMIES);
        config.conditions = List.of(cond);
        config.nextMap = "level_02";
        createPlayer();
        Entity enemy = createEnemy(50);
        initSystem();

        // Kill the enemy
        HealthComponent h = entityManager.getComponent(enemy, HealthComponent.class);
        h.hp = 0;
        h.isDead = true;

        AtomicReference<MapCompletedEvent> fired = new AtomicReference<>();
        eventBus.subscribe(MapCompletedEvent.class, fired::set);

        enterExitZone();
        system.update(0.016f);

        assertNotNull(fired.get());
        assertEquals("level_02", fired.get().nextMap);
    }

    // --- EXIT_ZONE gate tests ---

    @Test
    void doesNotCompleteWithoutEnteringExitZone() {
        config.conditions = List.of(); // no conditions = always met
        config.nextMap = "level_02";
        createPlayer();
        initSystem();

        AtomicReference<MapCompletedEvent> fired = new AtomicReference<>();
        eventBus.subscribe(MapCompletedEvent.class, fired::set);

        system.update(0.016f);

        assertNull(fired.get(), "Must not complete without entering exit zone");
    }

    @Test
    void completesOnlyWhenInExitZone() {
        config.conditions = List.of(); // no conditions
        config.nextMap = "level_02";
        createPlayer();
        initSystem();

        AtomicReference<MapCompletedEvent> fired = new AtomicReference<>();
        eventBus.subscribe(MapCompletedEvent.class, fired::set);

        enterExitZone();
        system.update(0.016f);

        assertNotNull(fired.get());
    }

    @Test
    void leavingExitZonePreventsCompletion() {
        Condition cond = new Condition(ConditionType.KILL_ALL_ENEMIES);
        config.conditions = List.of(cond);
        config.nextMap = "level_02";
        createPlayer();
        Entity enemy = createEnemy(10);
        initSystem();

        AtomicReference<MapCompletedEvent> fired = new AtomicReference<>();
        eventBus.subscribe(MapCompletedEvent.class, fired::set);

        // Enter zone, but enemy alive
        enterExitZone();
        system.update(0.016f);
        assertNull(fired.get());

        // Leave zone, then kill enemy
        leaveExitZone();
        HealthComponent h = entityManager.getComponent(enemy, HealthComponent.class);
        h.hp = 0;
        h.isDead = true;
        system.update(0.016f);
        assertNull(fired.get(), "Left exit zone, should not complete");

        // Re-enter zone
        enterExitZone();
        system.update(0.016f);
        assertNotNull(fired.get());
    }

    // --- requireAll tests ---

    @Test
    void requireAllFalse_anyConditionSuffices() {
        Condition killAll = new Condition(ConditionType.KILL_ALL_ENEMIES);
        Condition reachZone = new Condition(ConditionType.REACH_ZONE);
        reachZone.zoneId = "secret_room";
        config.conditions = List.of(killAll, reachZone);
        config.requireAll = false;
        config.nextMap = "level_02";
        createPlayer();
        createEnemy(50); // enemy alive, so KILL_ALL_ENEMIES = false
        initSystem();

        // Reach the zone (satisfies REACH_ZONE)
        eventBus.publish(new TriggerEvent(
                player, TriggerEvent.Type.TELEPORT, "secret_room", TriggerEvent.State.ENTER));

        AtomicReference<MapCompletedEvent> fired = new AtomicReference<>();
        eventBus.subscribe(MapCompletedEvent.class, fired::set);

        enterExitZone();
        system.update(0.016f);

        assertNotNull(fired.get(), "OR mode: one condition met should suffice");
    }

    @Test
    void requireAllTrue_allConditionsMustBeMet() {
        Condition killAll = new Condition(ConditionType.KILL_ALL_ENEMIES);
        Condition reachZone = new Condition(ConditionType.REACH_ZONE);
        reachZone.zoneId = "secret_room";
        config.conditions = List.of(killAll, reachZone);
        config.requireAll = true;
        config.nextMap = "level_02";
        createPlayer();
        createEnemy(50); // enemy alive
        initSystem();

        // Reach the zone (satisfies REACH_ZONE only)
        eventBus.publish(new TriggerEvent(
                player, TriggerEvent.Type.TELEPORT, "secret_room", TriggerEvent.State.ENTER));

        AtomicReference<MapCompletedEvent> fired = new AtomicReference<>();
        eventBus.subscribe(MapCompletedEvent.class, fired::set);

        enterExitZone();
        system.update(0.016f);
        assertNull(fired.get(), "AND mode: both conditions must be met");
    }

    @Test
    void requireAllTrue_completesWhenAllMet() {
        Condition killAll = new Condition(ConditionType.KILL_ALL_ENEMIES);
        Condition reachZone = new Condition(ConditionType.REACH_ZONE);
        reachZone.zoneId = "secret_room";
        config.conditions = List.of(killAll, reachZone);
        config.requireAll = true;
        config.nextMap = "level_02";
        createPlayer();
        Entity enemy = createEnemy(10);
        initSystem();

        // Kill enemy + reach zone
        HealthComponent h = entityManager.getComponent(enemy, HealthComponent.class);
        h.hp = 0;
        h.isDead = true;
        eventBus.publish(new TriggerEvent(
                player, TriggerEvent.Type.TELEPORT, "secret_room", TriggerEvent.State.ENTER));

        AtomicReference<MapCompletedEvent> fired = new AtomicReference<>();
        eventBus.subscribe(MapCompletedEvent.class, fired::set);

        enterExitZone();
        system.update(0.016f);
        assertNotNull(fired.get(), "AND mode: all conditions met, should complete");
    }

    // --- Edge cases ---

    @Test
    void firesOnlyOnce() {
        config.conditions = List.of();
        config.nextMap = "level_02";
        createPlayer();
        initSystem();

        AtomicReference<Integer> count = new AtomicReference<>(0);
        eventBus.subscribe(MapCompletedEvent.class, e -> count.set(count.get() + 1));

        enterExitZone();
        system.update(0.016f);
        system.update(0.016f);
        system.update(0.016f);

        assertEquals(1, count.get(), "MapCompletedEvent should fire only once");
    }

    @Test
    void nullConfigDoesNothing() {
        MapCompletionSystem s = new MapCompletionSystem(entityManager, eventBus, null);
        createPlayer();

        AtomicReference<MapCompletedEvent> fired = new AtomicReference<>();
        eventBus.subscribe(MapCompletedEvent.class, fired::set);

        enterExitZone();
        s.update(0.016f);

        assertNull(fired.get());
    }

    @Test
    void noExitZoneId_doesNothing() {
        config.exitZoneId = null;
        config.conditions = List.of();
        config.nextMap = "level_02";
        createPlayer();
        initSystem();

        AtomicReference<MapCompletedEvent> fired = new AtomicReference<>();
        eventBus.subscribe(MapCompletedEvent.class, fired::set);

        system.update(0.016f);
        assertNull(fired.get());
    }
}
