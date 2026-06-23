package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.TriggerComponent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.MapCompletedEvent;
import pl.shooter.engine.events.TriggerEvent;
import pl.shooter.engine.world.MapCompletionConfig;
import pl.shooter.engine.world.MapCompletionConfig.Condition;
import pl.shooter.engine.world.MapCompletionConfig.ConditionType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Evaluates map completion conditions each frame and triggers the map transition
 * once the player enters the designated exit zone while conditions are satisfied.
 * <p>
 * Flow:
 * <ol>
 *   <li>Each frame, evaluate declared conditions (KILL_ALL_ENEMIES, REACH_ZONE, etc.).</li>
 *   <li>Track whether the player is currently inside the exit zone (via TriggerEvent).</li>
 *   <li>When conditions pass AND player is in exit zone &rarr; publish {@link MapCompletedEvent}.</li>
 * </ol>
 */
public class MapCompletionSystem extends GameSystem {

    private final EventBus eventBus;
    private final MapCompletionConfig config;
    private boolean playerInExitZone = false;
    private boolean completed = false;
    private final Set<String> reachedZones = new HashSet<>();

    public MapCompletionSystem(EntityManager entityManager, EventBus eventBus, MapCompletionConfig config) {
        super(entityManager);
        this.eventBus = eventBus;
        this.config = config;

        eventBus.subscribe(TriggerEvent.class, this::onTrigger);
    }

    @Override
    public void update(float deltaTime) {
        if (completed || config == null || config.exitZoneId == null) return;

        boolean conditionsSatisfied = evaluateConditions();
        if (conditionsSatisfied && playerInExitZone) {
            completed = true;
            eventBus.publish(new MapCompletedEvent(config.nextMap));
        }
    }

    private boolean evaluateConditions() {
        List<Condition> conditions = config.conditions;
        if (conditions == null || conditions.isEmpty()) return true;

        if (config.requireAll) {
            for (Condition c : conditions) {
                if (!checkCondition(c)) return false;
            }
            return true;
        } else {
            for (Condition c : conditions) {
                if (checkCondition(c)) return true;
            }
            return false;
        }
    }

    private boolean checkCondition(Condition condition) {
        return switch (condition.type) {
            case KILL_ALL_ENEMIES -> areAllEnemiesDead();
            case REACH_ZONE -> reachedZones.contains(condition.zoneId);
            case COLLECT_ITEMS -> false; // Future extension
        };
    }

    private boolean areAllEnemiesDead() {
        List<Entity> enemies = entityManager.getEntitiesWithComponents(AIComponent.class, HealthComponent.class);
        for (Entity enemy : enemies) {
            if (entityManager.hasComponent(enemy, PlayerComponent.class)) continue;
            HealthComponent health = entityManager.getComponent(enemy, HealthComponent.class);
            if (health != null && !health.isDead && health.hp > 0) {
                return false;
            }
        }
        return true;
    }

    private void onTrigger(TriggerEvent event) {
        if (config == null || event.value == null) return;

        // Track exit zone entry/exit
        if (event.value.equals(config.exitZoneId) && event.type == TriggerEvent.Type.EXIT_ZONE) {
            playerInExitZone = (event.state == TriggerEvent.State.ENTER);
        }

        // Track REACH_ZONE conditions (player entering any named zone)
        if (event.state == TriggerEvent.State.ENTER
                && (event.type == TriggerEvent.Type.TELEPORT || event.type == TriggerEvent.Type.EXIT_ZONE)) {
            reachedZones.add(event.value);
        }
    }

    /** Allows external queries (e.g. UI hints). */
    public boolean areConditionsMet() {
        return evaluateConditions();
    }

    public boolean isCompleted() {
        return completed;
    }
}
