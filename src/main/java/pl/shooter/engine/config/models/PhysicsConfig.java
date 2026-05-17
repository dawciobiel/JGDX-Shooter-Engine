package pl.shooter.engine.config.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Physics engine settings. Loaded from data/configs/physics.toml.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class PhysicsConfig {
    @JsonProperty("gravity")
    public float gravity = 0.0f;
    
    @JsonProperty("friction")
    public float friction = 0.8f;
    
    @JsonProperty("restitution")
    public float restitution = 0.2f;
    
    @JsonProperty("pushForceMultiplier")
    public float pushForceMultiplier = 1.0f;
    
    @JsonProperty("baseKnockbackForce")
    public float baseKnockbackForce = 400.0f;
    
    @JsonProperty("knockbackDamping")
    public float knockbackDamping = 0.9f;
}
