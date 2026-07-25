package pl.shooter.engine.hud.element;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.hud.HUDPosition;
import pl.shooter.engine.hud.HUDTemplateEngine;

/**
 * Progress bar element (e.g., health bar, ammo bar).
 */
public class BarElement extends HUDElement {
    private final float width;
    private final float height;
    private final Color backgroundColor;
    private final Color fillColor;
    private final Color warningColor;
    private final Color criticalColor;
    private final String direction; // "horizontal" or "vertical"
    
    public BarElement(String id, String dataSource, HUDPosition position,
                     float width, float height, String backgroundColor, String fillColor,
                     String warningColor, String criticalColor, String direction) {
        super(id, dataSource, position);
        this.width = width;
        this.height = height;
        this.backgroundColor = Color.valueOf(backgroundColor);
        this.fillColor = Color.valueOf(fillColor);
        this.warningColor = Color.valueOf(warningColor);
        this.criticalColor = Color.valueOf(criticalColor);
        this.direction = direction;
    }
    
    @Override
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale) {
        // Simplified - will be implemented with proper context
    }
    
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale,
                      ShapeRenderer shapeRenderer, float viewportWidth, float viewportHeight) {
        if (!visible) return;
        
        var pos = position.calculatePosition(viewportWidth, viewportHeight, scale);
        float scaledWidth = width * scale;
        float scaledHeight = height * scale;
        
        // Get fill percentage from data source. dataSource is like "player.health", but the
        // template-engine keys are "<component>.<field>" (e.g. "health.percent"), so strip the
        // leading "player." segment — otherwise getNumericValue sees component "player" and returns 0.
        String component = dataSource.substring(dataSource.lastIndexOf('.') + 1);
        float fillPercent = templateEngine.getNumericValue(component + ".percent", player);
        fillPercent = MathUtils.clamp(fillPercent, 0f, 1f);
        
        // Determine fill colour proportionally to the fill fraction (no hard thresholds)
        Color actualFillColor = computeFillColor(fillPercent);
        
        // Render background
        shapeRenderer.setColor(backgroundColor);
        shapeRenderer.rect(pos.x, pos.y, scaledWidth, scaledHeight);
        
        // Render fill
        shapeRenderer.setColor(actualFillColor);
        
        if ("horizontal".equals(direction)) {
            shapeRenderer.rect(pos.x, pos.y, scaledWidth * fillPercent, scaledHeight);
        } else {
            // Vertical fill from bottom
            shapeRenderer.rect(pos.x, pos.y, scaledWidth, scaledHeight * fillPercent);
        }
    }

    /**
     * Fill colour chosen proportionally to the fill fraction (0..1), interpolated smoothly with
     * no hard thresholds: critical (0%) -> warning (50%) -> fill (100%). All colours come from config.
     * Uses a copy per call so the shared colour fields are never mutated.
     */
    private Color computeFillColor(float percent) {
        if (percent >= 0.5f) {
            float t = (percent - 0.5f) / 0.5f;              // 0..1 across the upper half
            return new Color(warningColor).lerp(fillColor, t);
        }
        float t = percent / 0.5f;                           // 0..1 across the lower half
        return new Color(criticalColor).lerp(warningColor, t);
    }
}
