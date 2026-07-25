package pl.shooter.engine.ecs;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Covers {@link EntityManager#getEntityById(int)} and the id -> Entity lookup
 * staying in lockstep with the entity set across every lifecycle operation.
 */
class EntityManagerTest {

    private EntityManager entityManager;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
    }

    @Test
    void getEntityById_returnsTheCreatedInstance() {
        Entity entity = entityManager.createEntity();

        assertSame(entity, entityManager.getEntityById(entity.getId()));
    }

    @Test
    void getEntityById_resolvesEachEntityIndependently() {
        Entity first = entityManager.createEntity();
        Entity second = entityManager.createEntity();

        assertNotEquals(first.getId(), second.getId());
        assertSame(first, entityManager.getEntityById(first.getId()));
        assertSame(second, entityManager.getEntityById(second.getId()));
    }

    @Test
    void getEntityById_returnsNullForUnknownId() {
        entityManager.createEntity();

        assertNull(entityManager.getEntityById(9999));
    }

    @Test
    void removeEntity_dropsItFromLookupButKeepsOthers() {
        Entity keep = entityManager.createEntity();
        Entity remove = entityManager.createEntity();

        entityManager.removeEntity(remove);

        assertNull(entityManager.getEntityById(remove.getId()));
        assertFalse(entityManager.isValid(remove));
        assertSame(keep, entityManager.getEntityById(keep.getId()));
        assertTrue(entityManager.isValid(keep));
    }

    @Test
    void restoreEntity_isResolvableById() {
        Entity restored = entityManager.restoreEntity(42);

        assertSame(restored, entityManager.getEntityById(42));
        assertTrue(entityManager.isValid(restored));
    }

    @Test
    void clear_emptiesTheLookup() {
        Entity entity = entityManager.createEntity();

        entityManager.clear();

        assertNull(entityManager.getEntityById(entity.getId()));
        assertTrue(entityManager.getAllEntities().isEmpty());
    }
}
