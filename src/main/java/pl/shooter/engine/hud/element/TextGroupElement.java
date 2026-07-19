package pl.shooter.engine.hud.element;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.hud.HUDPosition;
import pl.shooter.engine.hud.HUDTemplateEngine;

import java.util.ArrayList;
import java.util.List;

/**
 * Group of text elements rendered at the same base position.
 */
public class TextGroupElement extends HUDElement {
    private static class SubElement {
        final String template;
        final int fontSize;
        final Color color;
        final boolean shadow;
        final Color shadowColor;
        final float shadowOffsetX;
        final float shadowOffsetY;
        final float offsetX;
        final float offsetY;
        
        SubElement(String template, int fontSize, String color, boolean shadow,
                  String shadowColor, float shadowOffsetX, float shadowOffsetY,
                  float offsetX, float offsetY) {
            this.template = template;
            this.fontSize = fontSize;
            this.color = Color.valueOf(color);
            this.shadow = shadow;
            this.shadowColor = Color.valueOf(shadowColor);
            this.shadowOffsetX = shadowOffsetX;
            this.shadowOffsetY = shadowOffsetY;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
        }
    }
    
    private final List<SubElement> subElements;
    
    public TextGroupElement(String id, String dataSource, HUDPosition position) {
        super(id, dataSource, position);
        this.subElements = new ArrayList<>();
    }
    
    public void addSubElement(String template, int fontSize, String color, boolean shadow,
                             String shadowColor, float shadowOffsetX, float shadowOffsetY,
                             float offsetX, float offsetY) {
        subElements.add(new SubElement(template, fontSize, color, shadow, shadowColor,
                                       shadowOffsetX, shadowOffsetY, offsetX, offsetY));
    }
    
    @Override
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale) {
        // Simplified - will be implemented with proper context
    }
    
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale,
                      SpriteBatch batch, BitmapFont font, float viewportWidth, float viewportHeight) {
        if (!visible) return;
        
        var basePos = position.calculatePosition(viewportWidth, viewportHeight, scale);
        
        for (SubElement sub : subElements) {
            String text = templateEngine.processTemplate(sub.template, player);
            if (text.isEmpty()) continue;
            
            float x = basePos.x + sub.offsetX * scale;
            float y = basePos.y + sub.offsetY * scale;
            
            font.getData().setScale(sub.fontSize / 18f);
            
            if (sub.shadow) {
                font.setColor(sub.shadowColor);
                font.draw(batch, text, x + sub.shadowOffsetX, y + sub.shadowOffsetY);
            }
            
            font.setColor(sub.color);
            font.draw(batch, text, x, y);
            
            font.getData().setScale(1f);
        }
    }
}
