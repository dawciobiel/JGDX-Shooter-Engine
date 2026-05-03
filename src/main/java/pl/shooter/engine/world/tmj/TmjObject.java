package pl.shooter.engine.world.tmj;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TmjObject {
    public int id;
    public String name;
    public String type;
    public float x;
    public float y;
    public List<TmjProperty> properties;
}
