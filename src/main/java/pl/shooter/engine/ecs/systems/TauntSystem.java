package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.MessageEvent;
import pl.shooter.engine.events.TauntEvent;

/**
 * Decides when a taunt is earned. {@code SoundSystem} plays it; this system owns the "when".
 * <p>
 * The two directions are deliberately asymmetric, because their frequency is:
 * <ul>
 *   <li><b>The player killing enemies</b> happens constantly, so a taunt per kill is noise. It takes
 *       a streak — {@link GameplayConfig#tauntKillThreshold} kills inside
 *       {@link GameplayConfig#tauntKillWindow} — and comes with a message on the HUD.</li>
 *   <li><b>An enemy killing the player</b> happens once and ends the round, so it taunts straight
 *       away. Gating that behind a streak would mean it never fired.</li>
 * </ul>
 * Previously {@code DamageSystem} published a {@link TauntEvent} on every death with no condition at
 * all, which is what made taunts drown out everything else.
 */
public class TauntSystem extends GameSystem {

    private final EventBus eventBus;
    private final GameplayConfig gameplayConfig;

    private int killCount = 0;
    private float streakTimer = 0f;

    public TauntSystem(EntityManager entityManager, EventBus eventBus, GameplayConfig gameplayConfig) {
        super(entityManager);
        this.eventBus = eventBus;
        this.gameplayConfig = gameplayConfig;
        eventBus.subscribe(DeathEvent.class, this::handleDeath);
    }

    @Override
    public void update(float deltaTime) {
        if (streakTimer > 0f) {
            streakTimer -= deltaTime;
            if (streakTimer <= 0f) {
                killCount = 0;
            }
        }
    }

    private void handleDeath(DeathEvent event) {
        if (!gameplayConfig.tauntsEnabled) return;

        Entity attacker = entityManager.getEntityById(event.attackerId);
        if (attacker == null || isDead(attacker)) return;

        if (entityManager.hasComponent(attacker, PlayerComponent.class)) {
            countTowardsStreak(attacker);
        } else if (entityManager.hasComponent(event.victim, PlayerComponent.class)) {
            // An enemy finished the player off — a one-off, so no streak to build.
            eventBus.publish(new TauntEvent(attacker));
        }
    }

    private void countTowardsStreak(Entity player) {
        killCount++;
        streakTimer = gameplayConfig.tauntKillWindow;

        if (killCount < gameplayConfig.tauntKillThreshold) return;

        eventBus.publish(new TauntEvent(player));
        eventBus.publish(new MessageEvent(killCount + " KILLS!", 1.5f));
        // Start counting again, so a long spree taunts every N kills instead of on every kill past N.
        killCount = 0;
        streakTimer = 0f;
    }

    private boolean isDead(Entity entity) {
        HealthComponent health = entityManager.getComponent(entity, HealthComponent.class);
        return health != null && health.hp <= 0;
    }
}
