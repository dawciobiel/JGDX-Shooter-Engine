package pl.shooter.engine.world.tmj;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class TmjMap {
    public int width;
    public int height;
    public int tilewidth;
    public int tileheight;
    public List<TmjLayer> layers;
}
