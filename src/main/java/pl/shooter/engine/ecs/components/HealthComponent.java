package pl.shooter.engine.ecs.components;

import com.badlogic.gdx.graphics.Color;
import com.fasterxml.jackson.annotation.JsonIgnore;
import pl.shooter.engine.ecs.Component;

/**
 * Stores health data and corpse/blood settings for entities.
 */
public class

HealthComponent implements Component {
    public float hp = 100f;
    public float maxHp = 100f;
    
    @JsonIgnore
    public boolean isDead = false;
    public boolean isIndestructible = false;
    public boolean canBeDestroyed = false;
    @JsonIgnore
    public float deathTimer = 0f;
    public float corpseDuration = 3.0f;
    public boolean corpseStayPermanent = false;
    
    public boolean hasBlood = true;
    public Color bloodColor = new Color(0.8f, 0, 0, 1); 
    public float bloodSize = 25f;

    public HealthComponent() {} 

    public HealthComponent(float hp) {
        this.hp = hp;
        this.maxHp = hp;
    }
}
