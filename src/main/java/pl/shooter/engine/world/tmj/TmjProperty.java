package pl.shooter.engine.world.tmj;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TmjProperty {
    public String name;
    public Object value;
}
