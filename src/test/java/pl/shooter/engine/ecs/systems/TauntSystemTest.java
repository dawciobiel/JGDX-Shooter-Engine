package pl.shooter.engine.ecs.systems;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.MessageEvent;
import pl.shooter.engine.events.TauntEvent;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers when a taunt is earned. The old behaviour — one taunt per death, unconditionally — is what
 * made taunts drown out everything else, so the conditions are worth pinning down.
 */
class TauntSystemTest {

    private EntityManager entityManager;
    private EventBus eventBus;
    private GameplayConfig gameplay;
    private List<TauntEvent> taunts;
    private List<MessageEvent> messages;

    private Entity player;
    private Entity enemy;
    private TauntSystem system;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
        eventBus = new EventBus();
        gameplay = new GameplayConfig();
        gameplay.tauntKillThreshold = 4;
        gameplay.tauntKillWindow = 2.0f;

        taunts = new ArrayList<>();
        messages = new ArrayList<>();
        eventBus.subscribe(TauntEvent.class, taunts::add);
        eventBus.subscribe(MessageEvent.class, messages::add);

        player = entityManager.createEntity();
        entityManager.addComponent(player, new PlayerComponent());
        entityManager.addComponent(player, aliveHealth());

        enemy = entityManager.createEntity();
        entityManager.addComponent(enemy, aliveHealth());

        system = new TauntSystem(entityManager, eventBus, gameplay);
    }

    private HealthComponent aliveHealth() {
        HealthComponent health = new HealthComponent();
        health.hp = 100;
        health.maxHp = 100;
        return health;
    }

    /** A kill scored by the given attacker on the given victim. */
    private void kill(Entity attacker, Entity victim) {
        eventBus.publish(new DeathEvent(victim, attacker.getId()));
    }

    @Test
    void thePlayerDoesNotTauntBeforeReachingTheStreak() {
        for (int i = 0; i < 3; i++) {
            kill(player, enemy);
        }

        assertTrue(taunts.isEmpty(), "taunted after only 3 of the required 4 kills");
    }

    @Test
    void thePlayerTauntsOnReachingTheStreak() {
        for (int i = 0; i < 4; i++) {
            kill(player, enemy);
        }

        assertEquals(1, taunts.size());
        assertEquals(1, messages.size(), "the streak should also announce itself on the HUD");
    }

    @Test
    void theStreakRestartsAfterTaunting() {
        // Otherwise every kill past the threshold would taunt, which is the spam we removed.
        for (int i = 0; i < 7; i++) {
            kill(player, enemy);
        }

        assertEquals(1, taunts.size(), "a 7-kill spree should taunt once, not four times");
    }

    @Test
    void killsSpreadTooFarApartDoNotCount() {
        kill(player, enemy);
        kill(player, enemy);
        advance(gameplay.tauntKillWindow + 0.1f);
        kill(player, enemy);
        kill(player, enemy);

        assertTrue(taunts.isEmpty(), "kills either side of the window must not add up");
    }

    @Test
    void anEnemyKillingThePlayerTauntsImmediately() {
        // A one-off event: gating it behind a streak would mean it never fires.
        kill(enemy, player);

        assertEquals(1, taunts.size());
        assertTrue(messages.isEmpty(), "the HUD message belongs to the player's streak only");
    }

    @Test
    void disablingTauntsInTheConfigSilencesEverything() {
        gameplay.tauntsEnabled = false;

        for (int i = 0; i < 10; i++) {
            kill(player, enemy);
        }
        kill(enemy, player);

        assertTrue(taunts.isEmpty(), "the master switch must silence both directions");
    }

    /** Runs the clock of the system under test forward in small steps, as the engine would. */
    private void advance(float seconds) {
        for (float elapsed = 0; elapsed < seconds; elapsed += 0.1f) {
            system.update(0.1f);
        }
    }
}
