package pl.shooter.engine.ecs.components;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HealthComponentTest {

    @Test
    void testHealthInitialization() {
        HealthComponent health = new HealthComponent(100f);
        assertEquals(100f, health.hp);
        assertEquals(100f, health.maxHp);
        assertFalse(health.isDead);
    }

    @Test
    void testIsDeadFlag() {
        HealthComponent health = new HealthComponent(100f);
        health.hp = 0;
        // The component itself doesn't update isDead, the DamageSystem usually does.
        // But we can check the default state.
        assertFalse(health.isDead);
        health.isDead = true;
        assertTrue(health.isDead);
    }
}
