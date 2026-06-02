package pl.shooter.engine.config.loader;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.electronwill.nightconfig.core.Config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Unified, format-agnostic representation of configuration data.
 * Powered by night-config for robust hierarchical access.
 */
public class ConfigNode {
    private final Config config;
    private String path;

    public ConfigNode(Config config) {
        this.config = config != null ? config : Config.inMemory();
    }

    public ConfigNode(Map<String, Object> data) {
        this.config = Config.inMemory();
        if (data != null) {
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                config.add(entry.getKey(), entry.getValue());
            }
        }
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getString(String key, String defaultValue) {
        return config.getOrElse(key, defaultValue);
    }

    public int getInt(String key, int defaultValue) {
        Number n = config.get(key);
        return n != null ? n.intValue() : defaultValue;
    }

    public float getFloat(String key, float defaultValue) {
        Number n = config.get(key);
        return n != null ? n.floatValue() : defaultValue;
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        return config.getOrElse(key, defaultValue);
    }

    public Color getColor(String key, Color defaultColor) {
        String hex = getString(key, null);
        if (hex == null) {
            // Try to load as RGB/RGBA components if it's a sub-config
            Config sub = config.get(key);
            if (sub != null) {
                float r = sub.getOrElse("r", 1.0f);
                float g = sub.getOrElse("g", 1.0f);
                float b = sub.getOrElse("b", 1.0f);
                float a = sub.getOrElse("a", 1.0f);
                return new Color(r, g, b, a);
            }
            return defaultColor;
        }
        try {
            if (hex.startsWith("#")) hex = hex.substring(1);
            return Color.valueOf(hex);
        } catch (Exception e) {
            return defaultColor;
        }
    }

    public Vector2 getVector2(String key, Vector2 defaultValue) {
        Config sub = config.get(key);
        if (sub == null) return defaultValue;
        return new Vector2(
            ((Number) sub.getOrElse("x", 0f)).floatValue(),
            ((Number) sub.getOrElse("y", 0f)).floatValue()
        );
    }

    public <E extends Enum<E>> E getEnum(String key, Class<E> enumClass, E defaultValue) {
        String name = getString(key, null);
        if (name == null) return defaultValue;
        try {
            return Enum.valueOf(enumClass, name.toUpperCase());
        } catch (Exception e) {
            return defaultValue;
        }
    }

    public ConfigNode getNode(String key) {
        Object val = config.get(key);
        if (val instanceof Config) {
            return new ConfigNode((Config) val);
        }
        return new ConfigNode(Config.inMemory());
    }

    public List<Object> getList(String key) {
        return config.getOrElse(key, Collections.emptyList());
    }

    public List<String> getStringList(String key) {
        List<Object> raw = getList(key);
        if (raw.isEmpty()) return Collections.emptyList();
        List<String> result = new ArrayList<>();
        for (Object o : raw) {
            if (o != null) result.add(o.toString());
        }
        return result;
    }

    public boolean has(String key) {
        return config.contains(key);
    }

    public Map<String, Object> asMap() {
        return config.valueMap();
    }
    
    public Config getConfig() {
        return config;
    }
}
