package pl.shooter.engine.ecs.systems;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.BurningComponent;
import pl.shooter.engine.ecs.components.DamageRequest;
import pl.shooter.engine.ecs.components.HealthComponent;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BurningSystemTest {
    private EntityManager entityManager;
    private BurningSystem burningSystem;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
        burningSystem = new BurningSystem(entityManager);
    }

    @Test
    void testBurningDamageAccumulation() {
        Entity victim = entityManager.createEntity();
        HealthComponent health = new HealthComponent(100f);
        entityManager.addComponent(victim, health);
        
        // 10 damage per second, 3 seconds duration
        BurningComponent burning = new BurningComponent(10f, 3f, 999);
        entityManager.addComponent(victim, burning);

        // Update with 0.5s -> should accumulate 5 damage
        burningSystem.update(0.5f);
        
        List<Entity> damaged = entityManager.getEntitiesWithComponents(DamageRequest.class);
        assertFalse(damaged.isEmpty(), "Victim should have a DamageRequest");
        
        DamageRequest request = entityManager.getComponent(victim, DamageRequest.class);
        assertEquals(5, request.damage, "Accumulated damage should be 5");
        assertEquals(0, burning.accumulator, "Accumulator should be reset after applying damage");
        assertEquals(2.5f, burning.timer, "Timer should be decremented");
    }

    @Test
    void testBurningExpiration() {
        Entity victim = entityManager.createEntity();
        entityManager.addComponent(victim, new HealthComponent(100f));
        
        BurningComponent burning = new BurningComponent(10f, 0.1f, 999);
        entityManager.addComponent(victim, burning);

        burningSystem.update(0.2f); // Duration is 0.1s
        
        assertFalse(entityManager.hasComponent(victim, BurningComponent.class), "BurningComponent should be removed after duration expires");
    }

    @Test
    void testBurningStopsOnDeath() {
        Entity victim = entityManager.createEntity();
        HealthComponent health = new HealthComponent(100f);
        health.isDead = true;
        entityManager.addComponent(victim, health);
        
        BurningComponent burning = new BurningComponent(10f, 3f, 999);
        entityManager.addComponent(victim, burning);

        burningSystem.update(0.1f);
        
        assertFalse(entityManager.hasComponent(victim, BurningComponent.class), "BurningComponent should be removed if entity is dead");
    }
}
