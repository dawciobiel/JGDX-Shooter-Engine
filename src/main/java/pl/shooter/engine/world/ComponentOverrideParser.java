package pl.shooter.engine.world;

import java.util.LinkedHashMap;
import java.util.Map;

import pl.shooter.engine.logging.EngineLoggers;

/**
 * Translates the flat custom properties of a Tiled object into a nested
 * component-override map (component alias &rarr; field values).
 *
 * <p>Tiled properties are flat key/value pairs, so nesting is expressed with dots:</p>
 *
 * <pre>
 * comp.LootDrop.prefab = entities/prefabs/PICKUP_medkit_std/config.json
 * comp.LootDrop.chance = 0.5
 * comp.Health.maxHealth = 250
 * </pre>
 *
 * <p>parses into</p>
 *
 * <pre>
 * { "LootDrop": { "prefab": "...", "chance": 0.5 }, "Health": { "maxHealth": 250 } }
 * </pre>
 *
 * <p>which {@link pl.shooter.engine.config.PrefabService#withOverrides} deep-merges on top of
 * the prefab's components, giving a single map-placed unit different values than the rest of
 * its type. A property with no field part (e.g. {@code comp.Obstacle}) adds the component with
 * its default values.</p>
 */
public final class ComponentOverrideParser {
    /** Prefix marking a Tiled object property as a per-instance component override. */
    public static final String PREFIX = "comp.";

    private ComponentOverrideParser() {}

    /**
     * Extracts the {@link #PREFIX}-prefixed entries of {@code properties} into a nested map.
     * Properties without the prefix are ignored; malformed ones are skipped with a warning.
     *
     * @return the overrides, never {@code null} (empty when there are none)
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> parse(Map<String, Object> properties) {
        Map<String, Object> overrides = new LinkedHashMap<>();
        if (properties == null || properties.isEmpty()) return overrides;

        for (Map.Entry<String, Object> property : properties.entrySet()) {
            String key = property.getKey();
            if (key == null || !key.startsWith(PREFIX)) continue;

            String path = key.substring(PREFIX.length());
            String[] segments = path.split("\\.", -1);
            if (hasEmptySegment(segments)) {
                EngineLoggers.ENGINE.warn("Ignoring map object property '{}': expected '{}<Component>.<field>'.", key, PREFIX);
                continue;
            }

            // A bare 'comp.<Alias>' adds the component with its default values.
            if (segments.length == 1) {
                overrides.computeIfAbsent(segments[0], alias -> new LinkedHashMap<String, Object>());
                continue;
            }

            Map<String, Object> target = overrides;
            boolean resolved = true;
            for (int i = 0; i < segments.length - 1; i++) {
                Object child = target.computeIfAbsent(segments[i], k -> new LinkedHashMap<String, Object>());
                if (!(child instanceof Map)) {
                    EngineLoggers.ENGINE.warn("Ignoring map object property '{}': '{}' is already set to a plain value.", key, segments[i]);
                    resolved = false;
                    break;
                }
                target = (Map<String, Object>) child;
            }
            if (!resolved) continue;

            String field = segments[segments.length - 1];
            if (target.get(field) instanceof Map) {
                EngineLoggers.ENGINE.warn("Ignoring map object property '{}': '{}' already holds nested overrides.", key, field);
                continue;
            }
            target.put(field, property.getValue());
        }
        return overrides;
    }

    private static boolean hasEmptySegment(String[] segments) {
        for (String segment : segments) {
            if (segment.isEmpty()) return true;
        }
        return false;
    }
}
