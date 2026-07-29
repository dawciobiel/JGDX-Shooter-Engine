package pl.shooter.engine.hud;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.InventoryComponent;
import pl.shooter.engine.ecs.components.PlayerStatsComponent;
import pl.shooter.engine.ecs.components.ScoreComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;

/**
 * Template engine for processing HUD template strings.
 * Replaces placeholders like {weapon.magazineAmmo} with actual values from ECS components.
 */
public class HUDTemplateEngine {
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{([^}]+)\\}");
    
    private final EntityManager entityManager;
    private final Map<String, Object> globalContext;
    
    public HUDTemplateEngine(EntityManager entityManager) {
        this.entityManager = entityManager;
        this.globalContext = new HashMap<>();
    }
    
    /**
     * Set a global context value (e.g., system messages).
     */
    public void setGlobalValue(String key, Object value) {
        globalContext.put(key, value);
    }
    
    /**
     * Process a template string and replace placeholders with actual values.
     */
    public String processTemplate(String template, Entity player) {
        if (template == null) return "";
        
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(template);
        StringBuffer result = new StringBuffer();
        
        while (matcher.find()) {
            String placeholder = matcher.group(1);
            String value = resolvePlaceholder(placeholder, player);
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        
        matcher.appendTail(result);
        return result.toString();
    }
    
    /**
     * Resolve a single placeholder to its actual value.
     */
    private String resolvePlaceholder(String placeholder, Entity player) {
        // Handle global context (e.g., {message})
        if (globalContext.containsKey(placeholder)) {
            Object value = globalContext.get(placeholder);
            return value != null ? value.toString() : "";
        }
        
        // Handle ECS component data
        String[] parts = placeholder.split("\\.");
        if (parts.length < 2) return "";
        
        String componentType = parts[0];
        String field = parts[1];
        
        switch (componentType) {
            case "health":
                return resolveHealth(field, player);
            case "stats":
                return resolveStats(field, player);
            case "score":
                return resolveScore(field, player);
            case "weapon":
                return resolveWeapon(field, player);
            default:
                return "";
        }
    }
    
    private String resolveHealth(String field, Entity player) {
        HealthComponent health = entityManager.getComponent(player, HealthComponent.class);
        if (health == null) return "";
        
        switch (field) {
            case "hp":
                // Never display negative HP — overkill damage drives health.hp below 0.
                return String.valueOf(Math.max(0, (int) health.hp));
            case "maxHp":
                return String.valueOf((int) health.maxHp);
            case "percent":
                return String.valueOf(Math.max(0, (int) ((health.hp / health.maxHp) * 100)));
            default:
                return "";
        }
    }
    
    private String resolveStats(String field, Entity player) {
        PlayerStatsComponent stats = entityManager.getComponent(player, PlayerStatsComponent.class);
        if (stats == null) return "";
        
        switch (field) {
            case "kills":
                return String.valueOf(stats.getKills());
            case "deaths":
                return String.valueOf(stats.deaths);
            case "accuracy":
                return String.valueOf(Math.round(stats.getAccuracy() * 100f));
            default:
                return "";
        }
    }
    
    private String resolveScore(String field, Entity player) {
        ScoreComponent score = entityManager.getComponent(player, ScoreComponent.class);
        if (score == null) return "";
        
        switch (field) {
            case "score":
                return String.valueOf((int) score.score);
            case "wave":
                return String.valueOf(score.wave);
            default:
                return "";
        }
    }
    
    private String resolveWeapon(String field, Entity player) {
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        if (inv == null) return "";
        
        WeaponComponent weapon = inv.getActiveWeapon();
        if (weapon == null) return "";
        
        switch (field) {
            case "name":
                return weapon.name != null ? weapon.name : "";
            case "ammoText":
                return ammoText(weapon, inv);
            case "magazineAmmo":
                return String.valueOf(weapon.magazineAmmo);
            case "reserveAmmo":
                int reserve = (weapon.ammoId != null) ? inv.getAmmoCount(weapon.ammoId) : 0;
                return String.valueOf(reserve);
            case "maxMagazineAmmo":
                return String.valueOf(weapon.magazineSize);
            case "id":
                return weapon.id != null ? weapon.id : "";
            default:
                return "";
        }
    }

    /**
     * The whole ammunition readout, empty for a weapon that spends nothing.
     * <p>
     * A single placeholder rather than the two numeric ones, because the layout composes the label, the
     * counts and the slash into one string — {@code "AMMO: {weapon.magazineAmmo} / {weapon.reserveAmmo}"}
     * — so substituting only the numbers could never remove {@code "AMMO: "} or the slash. A blade
     * would read {@code AMMO: 0 / 0} and look like an empty, unusable weapon.
     * <p>
     * Empty rather than an infinity sign: the HUD font is generated from
     * {@code DEFAULT_CHARS} plus the Polish letters, so {@code ∞} has no glyph and would silently
     * render as nothing at all — which is the same outcome, arrived at by accident.
     */
    private String ammoText(WeaponComponent weapon, InventoryComponent inv) {
        if (!weapon.consumesAmmo) return "";

        int reserve = (weapon.ammoId != null) ? inv.getAmmoCount(weapon.ammoId) : 0;
        return "AMMO: " + weapon.magazineAmmo + " / " + reserve;
    }
    
    /**
     * Get numeric value for calculations (e.g., bar percentages).
     */
    public float getNumericValue(String placeholder, Entity player) {
        String[] parts = placeholder.split("\\.");
        if (parts.length < 2) return 0f;
        
        String componentType = parts[0];
        String field = parts[1];
        
        switch (componentType) {
            case "health":
                HealthComponent health = entityManager.getComponent(player, HealthComponent.class);
                if (health == null) return 0f;
                switch (field) {
                    case "hp":
                        return health.hp;
                    case "maxHp":
                        return health.maxHp;
                    case "percent":
                        return health.hp / health.maxHp;
                    default:
                        return 0f;
                }
            case "stats":
                PlayerStatsComponent stats = entityManager.getComponent(player, PlayerStatsComponent.class);
                if (stats == null) return 0f;
                switch (field) {
                    case "kills":
                        return stats.getKills();
                    case "deaths":
                        return stats.deaths;
                    case "accuracy":
                        return stats.getAccuracy();
                    default:
                        return 0f;
                }
            case "score":
                ScoreComponent score = entityManager.getComponent(player, ScoreComponent.class);
                if (score == null) return 0f;
                switch (field) {
                    case "score":
                        return score.score;
                    case "wave":
                        return score.wave;
                    default:
                        return 0f;
                }
            case "weapon":
                InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
                if (inv == null) return 0f;
                WeaponComponent weapon = inv.getActiveWeapon();
                if (weapon == null) return 0f;
                switch (field) {
                    case "magazineAmmo":
                        return weapon.magazineAmmo;
                    case "reserveAmmo":
                        return (weapon.ammoId != null) ? inv.getAmmoCount(weapon.ammoId) : 0;
                    case "maxMagazineAmmo":
                        return weapon.magazineSize;
                    default:
                        return 0f;
                }
            default:
                return 0f;
        }
    }
}
