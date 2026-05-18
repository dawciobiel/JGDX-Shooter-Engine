package pl.shooter.engine.ecs;

import org.slf4j.Logger;
import pl.shooter.engine.logging.EngineLoggers;

/**
 * Base class for all game systems that process entities every frame.
 */
public abstract class GameSystem {
    protected final EntityManager entityManager;
    private static final Logger logger = EngineLoggers.ECS;

    public GameSystem(EntityManager entityManager) {
        this.entityManager = entityManager;
        logger.debug("EntityManager hash: {}", System.identityHashCode(entityManager));
    }

    /**
     * Update the system logic.
     * @param deltaTime Time elapsed since the last frame in seconds.
     */
    public abstract void update(float deltaTime);

    /**
     * Optional cleanup of system resources.
     */
    public void dispose() {
        // Default implementation does nothing
    }

    /**
     * Optional reaction to window resize.
     */
    public void resize(int width, int height) {
        // Default implementation does nothing
    }
}
