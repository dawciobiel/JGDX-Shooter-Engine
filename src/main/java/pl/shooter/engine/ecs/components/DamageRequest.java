package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Component added to entities that should receive damage.
 */
public class DamageRequest implements Component {
    public int attackerId;
    public int damage;
    public String weaponId;
    
    // Knockback force applied to the victim
    public float knockbackX;
    public float knockbackY;

    public DamageRequest() {}

    public DamageRequest(int attackerId, int damage) {
        this(attackerId, damage, 0, 0, null);
    }

    public DamageRequest(int attackerId, int damage, float kbX, float kbY) {
        this(attackerId, damage, kbX, kbY, null);
    }

    public DamageRequest(int attackerId, int damage, float kbX, float kbY, String weaponId) {
        this.attackerId = attackerId;
        this.damage = damage;
        this.knockbackX = kbX;
        this.knockbackY = kbY;
        this.weaponId = weaponId;
    }
}
