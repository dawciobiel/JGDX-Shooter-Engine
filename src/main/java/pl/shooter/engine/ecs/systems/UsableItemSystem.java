package pl.shooter.engine.ecs.systems;

import java.util.List;

import org.slf4j.Logger;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.InventoryComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.UsableItemComponent;
import pl.shooter.engine.input.GameAction;
import pl.shooter.engine.input.InputMapper;
import pl.shooter.engine.logging.EngineLoggers;

/**
 * Applies the consumable items a player carries.
 *
 * <p>Handles two inputs: {@code ITEM_NEXT} cycles the active consumable slot, and
 * {@code USE_ITEM} activates the active item, applying its data-driven
 * {@link UsableItemComponent} effect and consuming one unit. Only items carried as
 * consumables flow through here; instant health pickups keep applying on pickup.</p>
 */
public class UsableItemSystem extends GameSystem {
    private static final Logger logger = EngineLoggers.ECS;

    private final InputMapper inputMapper;

    public UsableItemSystem(EntityManager entityManager, InputMapper inputMapper) {
        super(entityManager);
        this.inputMapper = inputMapper;
    }

    @Override
    public void update(float deltaTime) {
        boolean wantsUse = inputMapper.isJustPressed(GameAction.USE_ITEM);
        boolean wantsNext = inputMapper.isJustPressed(GameAction.ITEM_NEXT);
        if (!wantsUse && !wantsNext) return;

        List<Entity> players = entityManager.getEntitiesWithComponents(
                PlayerComponent.class, InventoryComponent.class);

        for (Entity player : players) {
            HealthComponent health = entityManager.getComponent(player, HealthComponent.class);
            if (health != null && health.isDead) continue;

            InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
            if (wantsNext) inv.nextItem();
            if (wantsUse) useActiveItem(player, inv);
        }
    }

    private void useActiveItem(Entity player, InventoryComponent inv) {
        UsableItemComponent active = inv.getActiveUsable();
        if (active == null) return;

        // Only consume the item if the effect actually did something.
        if (!applyEffect(player, active)) return;

        if (active.consumedOnUse) {
            inv.consumeActive();
        }
        logger.debug("Player used item {} (effect={})", active.itemId, active.effect);
    }

    /** Applies the item's effect. Returns {@code false} when it had no effect. */
    private boolean applyEffect(Entity player, UsableItemComponent item) {
        switch (item.effect) {
            case HEAL:
                HealthComponent health = entityManager.getComponent(player, HealthComponent.class);
                if (health == null || health.hp >= health.maxHp) return false; // full health: don't waste it
                health.hp = Math.min(health.maxHp, health.hp + item.magnitude);
                return true;
            default:
                return false;
        }
    }
}
