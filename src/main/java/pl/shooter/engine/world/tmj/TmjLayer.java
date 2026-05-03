package pl.shooter.engine.world.tmj;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TmjLayer {
    public String name;
    public String type;
    public List<Integer> data; // For tilelayer
    public List<TmjObject> objects; // For objectgroup
}
