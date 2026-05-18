package pl.shooter.engine.save;

import java.util.ArrayList;
import java.util.List;

/**
 * Top-level container for a save file.
 */
public class SaveSnapshot {
    public int version = 1;
    public String mapId;
    public float playTime;
    public long timestamp;
    public List<EntitySnapshot> entities = new ArrayList<>();

    public SaveSnapshot() {
        this.timestamp = System.currentTimeMillis();
    }
}
