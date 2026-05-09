package pl.shooter.engine.config.loader;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Unified, format-agnostic representation of configuration data.
 */
public class ConfigNode {
    private final Map<String, Object> data;

    public ConfigNode(Map<String, Object> data) {
        this.data = data != null ? data : Collections.emptyMap();
    }

    public String getString(String key, String defaultValue) {
        Object val = data.get(key);
        return val != null ? val.toString() : defaultValue;
    }

    public int getInt(String key, int defaultValue) {
        Object val = data.get(key);
        if (val instanceof Number n) return n.intValue();
        try {
            return val != null ? Integer.parseInt(val.toString()) : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public float getFloat(String key, float defaultValue) {
        Object val = data.get(key);
        if (val instanceof Number n) return n.floatValue();
        try {
            return val != null ? Float.parseFloat(val.toString()) : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        Object val = data.get(key);
        if (val instanceof Boolean b) return b;
        return val != null ? Boolean.parseBoolean(val.toString()) : defaultValue;
    }

    public Color getColor(String key, Color defaultColor) {
        String hex = getString(key, null);
        if (hex == null) return defaultColor;
        try {
            return Color.valueOf(hex);
        } catch (Exception e) {
            return defaultColor;
        }
    }

    public Vector2 getVector2(String key, Vector2 defaultValue) {
        ConfigNode sub = getNode(key);
        if (sub.asMap().isEmpty()) return defaultValue;
        return new Vector2(sub.getFloat("x", 0), sub.getFloat("y", 0));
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

    @SuppressWarnings("unchecked")
    public ConfigNode getNode(String key) {
        Object val = data.get(key);
        if (val instanceof Map) {
            return new ConfigNode((Map<String, Object>) val);
        }
        return new ConfigNode(Collections.emptyMap());
    }

    @SuppressWarnings("unchecked")
    public List<Object> getList(String key) {
        Object val = data.get(key);
        if (val instanceof List) {
            return (List<Object>) val;
        }
        return Collections.emptyList();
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
        return data.containsKey(key);
    }

    public Map<String, Object> asMap() {
        return Collections.unmodifiableMap(data);
    }
}
