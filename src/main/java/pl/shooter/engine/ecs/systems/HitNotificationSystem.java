package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.MessageEvent;
import pl.shooter.engine.events.HitNotificationEvent;

/**
 * Handles hit notifications. Publishes a message if a player hits an enemy.
 */
public class HitNotificationSystem extends GameSystem {
    private final EventBus eventBus;
    private int hitCounter = 0;

    public HitNotificationSystem(EntityManager entityManager, EventBus eventBus) {
        super(entityManager);
        this.eventBus = eventBus;
        eventBus.subscribe(HitNotificationEvent.class, this::handleHit);
    }

    private void handleHit(HitNotificationEvent event) {
        boolean attackerIsPlayer = entityManager.hasComponent(event.attacker, PlayerComponent.class);
        boolean victimIsEnemy = entityManager.hasComponent(event.victim, AIComponent.class);

        if (attackerIsPlayer && victimIsEnemy) {
            hitCounter++;
            eventBus.publish(new MessageEvent("Trafienie! (" + hitCounter + ")", 1.0f));
        }
    }

    @Override
    public void update(float deltaTime) {}
}
