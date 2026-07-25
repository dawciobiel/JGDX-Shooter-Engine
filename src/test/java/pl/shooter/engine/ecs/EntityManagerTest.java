package pl.shooter.engine.ecs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Covers {@link EntityManager#getEntityById(int)} and the id -> Entity lookup
 * staying in lockstep with the entity set across every lifecycle operation, plus
 * {@link EntityManager#getEntitiesWithComponents} and the reverse component index
 * that backs it.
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

    // --- getEntitiesWithComponents / component index -----------------------------

    /** Marker components local to this test; Component is a no-method marker interface. */
    static class CompA implements Component {}
    static class CompB implements Component {}
    static class CompC implements Component {}
    static class CompD implements Component {}

    @Test
    void query_noArgsReturnsAllEntities() {
        Entity a = entityManager.createEntity();
        Entity b = entityManager.createEntity();

        assertEquals(Set.of(a, b), new HashSet<>(entityManager.getEntitiesWithComponents()));
    }

    @Test
    void query_unknownComponentReturnsEmpty() {
        entityManager.createEntity();

        assertTrue(entityManager.getEntitiesWithComponents(CompA.class).isEmpty());
    }

    @Test
    void query_singleComponentAndIntersection() {
        Entity ab = entityManager.createEntity();
        entityManager.addComponent(ab, new CompA());
        entityManager.addComponent(ab, new CompB());

        Entity aOnly = entityManager.createEntity();
        entityManager.addComponent(aOnly, new CompA());

        assertEquals(Set.of(ab, aOnly), new HashSet<>(entityManager.getEntitiesWithComponents(CompA.class)));
        assertEquals(Set.of(ab), new HashSet<>(entityManager.getEntitiesWithComponents(CompB.class)));
        assertEquals(Set.of(ab), new HashSet<>(entityManager.getEntitiesWithComponents(CompA.class, CompB.class)));
    }

    @Test
    void query_reflectsAddAndRemoveComponent() {
        Entity e = entityManager.createEntity();
        assertTrue(entityManager.getEntitiesWithComponents(CompA.class).isEmpty());

        entityManager.addComponent(e, new CompA());
        assertEquals(Set.of(e), new HashSet<>(entityManager.getEntitiesWithComponents(CompA.class)));

        entityManager.removeComponent(e, CompA.class);
        assertTrue(entityManager.getEntitiesWithComponents(CompA.class).isEmpty());
    }

    @Test
    void query_removeEntityDropsItFromEveryComponentSet() {
        Entity e = entityManager.createEntity();
        entityManager.addComponent(e, new CompA());
        entityManager.addComponent(e, new CompB());
        Entity keep = entityManager.createEntity();
        entityManager.addComponent(keep, new CompA());

        entityManager.removeEntity(e);

        assertEquals(Set.of(keep), new HashSet<>(entityManager.getEntitiesWithComponents(CompA.class)));
        assertTrue(entityManager.getEntitiesWithComponents(CompB.class).isEmpty());
    }

    @Test
    void query_clearEmptiesTheIndex() {
        Entity e = entityManager.createEntity();
        entityManager.addComponent(e, new CompA());

        entityManager.clear();

        assertTrue(entityManager.getEntitiesWithComponents(CompA.class).isEmpty());
    }

    /**
     * Differential test: under a long random sequence of create/add/remove/removeEntity
     * mutations, the index-backed {@link EntityManager#getEntitiesWithComponents} must return
     * exactly the same set as a brute-force filter over {@link EntityManager#getAllEntities()}
     * using {@link EntityManager#hasComponent} (which reads the component store directly, not the
     * index). Any index/store divergence surfaces as a mismatch.
     */
    @Test
    void query_matchesBruteForceUnderRandomMutations() {
        Random rnd = new Random(20260725L); // fixed seed → reproducible
        List<Class<? extends Component>> types = List.of(CompA.class, CompB.class, CompC.class, CompD.class);
        List<Entity> alive = new ArrayList<>();

        for (int step = 0; step < 3000; step++) {
            int op = rnd.nextInt(100);
            if (op < 45 || alive.isEmpty()) {
                Entity e = entityManager.createEntity();
                for (Class<? extends Component> t : types) {
                    if (rnd.nextBoolean()) entityManager.addComponent(e, newComponent(t));
                }
                alive.add(e);
            } else if (op < 65) {
                Entity e = alive.get(rnd.nextInt(alive.size()));
                entityManager.addComponent(e, newComponent(types.get(rnd.nextInt(types.size()))));
            } else if (op < 82) {
                Entity e = alive.get(rnd.nextInt(alive.size()));
                entityManager.removeComponent(e, types.get(rnd.nextInt(types.size())));
            } else {
                Entity e = alive.remove(rnd.nextInt(alive.size()));
                entityManager.removeEntity(e);
            }

            for (int q = 0; q < 4; q++) {
                int k = 1 + rnd.nextInt(3);
                List<Class<? extends Component>> query = new ArrayList<>();
                for (int i = 0; i < k; i++) query.add(types.get(rnd.nextInt(types.size())));
                @SuppressWarnings("unchecked")
                Class<? extends Component>[] q2 = query.toArray(new Class[0]);
                Set<Entity> expected = bruteForce(q2);
                Set<Entity> actual = new HashSet<>(entityManager.getEntitiesWithComponents(q2));
                assertEquals(expected, actual, "mismatch at step " + step + " query " + Arrays.toString(q2));
            }
        }
    }

    private Component newComponent(Class<? extends Component> type) {
        if (type == CompA.class) return new CompA();
        if (type == CompB.class) return new CompB();
        if (type == CompC.class) return new CompC();
        return new CompD();
    }

    /** Independent oracle: filter all entities via hasComponent (reads the store, not the index). */
    private Set<Entity> bruteForce(Class<? extends Component>[] classes) {
        Set<Entity> out = new HashSet<>();
        for (Entity e : entityManager.getAllEntities()) {
            boolean all = true;
            for (Class<? extends Component> c : classes) {
                if (!entityManager.hasComponent(e, c)) { all = false; break; }
            }
            if (all) out.add(e);
        }
        return out;
    }
}
