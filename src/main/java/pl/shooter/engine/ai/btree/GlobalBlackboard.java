package pl.shooter.engine.ai.btree;

import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ecs.Entity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared memory for all AI units to enable squad tactics.
 * Singleton implementation to ensure a single source of truth across all systems.
 */
public class GlobalBlackboard {
    private static final GlobalBlackboard INSTANCE = new GlobalBlackboard();
    private final Map<String, Object> data = new ConcurrentHashMap<>();

    private GlobalBlackboard() {}

    public static GlobalBlackboard getInstance() {
        return INSTANCE;
    }

    // Common shared keys
    public static final String PLAYER_LAST_POS = "player_last_pos";
    public static final String PLAYER_SPOTTED_TIME = "player_spotted_time";

    public void put(String key, Object value) {
        // pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Blackboard [{}] PUT: {} = {} (Ref: {})", System.identityHashCode(this), key, value, System.identityHashCode(value));
        data.put(key, value);
    }

    public Object get(String key) {
        return data.get(key);
    }

    public <T> T get(String key, Class<T> type) {
        Object val = data.get(key);
        if (type.isInstance(val)) return type.cast(val);
        return null;
    }
}
