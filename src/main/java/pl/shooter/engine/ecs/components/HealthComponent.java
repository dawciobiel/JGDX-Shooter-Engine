package pl.shooter.engine.ecs.components;

import com.badlogic.gdx.graphics.Color;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import pl.shooter.engine.ecs.Component;

/**
 * Stores health data and corpse/blood settings for entities.
 */
public class HealthComponent implements Component {
    @JsonProperty public float hp = 100f;
    @JsonProperty public float maxHp = 100f;

    @JsonIgnore
    public boolean isDead = false;
    @JsonProperty public boolean isIndestructible = false;
    @JsonProperty public boolean canBeDestroyed = false;
    @JsonIgnore
    public float deathTimer = 0f;
    @JsonProperty public float corpseDuration = 10.0f;
    @JsonProperty public boolean corpseStayPermanent = false;

    @JsonIgnore
    public float hitFlashTimer = 0f;

    @JsonIgnore
    public float damageNumberCooldown = 0f;

    @JsonProperty public boolean hasBlood = true;
    @JsonProperty public Color bloodColor = new Color(0.8f, 0, 0, 1); 
    @JsonProperty public float bloodSize = 25f;
    @JsonProperty public float bloodDecalDuration = 30.0f;
    public HealthComponent() {} 

    public HealthComponent(float hp) {
        this.hp = hp;
        this.maxHp = hp;
    }
}
