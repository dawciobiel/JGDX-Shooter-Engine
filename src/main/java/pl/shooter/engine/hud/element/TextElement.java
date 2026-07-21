package pl.shooter.engine.hud.element;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.hud.HUDPosition;
import pl.shooter.engine.hud.HUDTemplateEngine;

/**
 * Single text element HUD component.
 */
public class TextElement extends HUDElement {
    private final String template;
    private final int fontSize;
    private final Color color;
    private final boolean shadow;
    private final Color shadowColor;
    private final float shadowOffsetX;
    private final float shadowOffsetY;
    
    private final GlyphLayout layout = new GlyphLayout();
    
    public TextElement(String id, String dataSource, HUDPosition position, String template, 
                      int fontSize, String color, boolean shadow, String shadowColor,
                      float shadowOffsetX, float shadowOffsetY) {
        super(id, dataSource, position);
        this.template = template;
        this.fontSize = fontSize;
        this.color = Color.valueOf(color);
        this.shadow = shadow;
        this.shadowColor = Color.valueOf(shadowColor);
        this.shadowOffsetX = shadowOffsetX;
        this.shadowOffsetY = shadowOffsetY;
    }
    
    @Override
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale) {
        if (!visible) return;
        
        // Process template
        String text = templateEngine.processTemplate(template, player);
        if (text.isEmpty()) return;
        
        // Get batch from context (passed via template engine or other mechanism)
        // For now, we'll need to modify the signature or use a different approach
        // This is a simplified version - the actual implementation will need access to SpriteBatch and BitmapFont
    }
    
    /**
     * Full render method with batch and font parameters.
     */
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale,
                      SpriteBatch batch, BitmapFont font, float viewportWidth, float viewportHeight) {
        if (!visible) return;
        
        String text = templateEngine.processTemplate(template, player);
        if (text.isEmpty()) return;
        
        // Calculate position
        var pos = position.calculatePosition(viewportWidth, viewportHeight, scale);
        
        // Calculate text layout
        font.getData().setScale(fontSize / 18f); // Scale relative to default font size
        layout.setText(font, text);
        
        float x = pos.x;
        float y = pos.y;
        
        // Render shadow if enabled
        if (shadow) {
            font.setColor(shadowColor);
            font.draw(batch, text, x + shadowOffsetX, y + shadowOffsetY);
        }
        
        // Render main text
        font.setColor(color);
        font.draw(batch, text, x, y);
        
        // Reset font scale
        font.getData().setScale(1f);
    }
    
    /**
     * Render method with relative positioning within a panel.
     */
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale,
                      SpriteBatch batch, BitmapFont font, float viewportWidth, float viewportHeight,
                      float panelX, float panelY) {
        if (!visible) return;
        
        String text = templateEngine.processTemplate(template, player);
        if (text.isEmpty()) return;
        
        // Calculate relative position within panel
        var pos = position.calculatePositionRelative(scale);
        
        // Calculate absolute position by adding panel position
        float x = panelX + pos.x;
        float y = panelY + pos.y;
        
        // Calculate text layout
        font.getData().setScale(fontSize / 18f);
        layout.setText(font, text);
        
        // Render shadow if enabled
        if (shadow) {
            font.setColor(shadowColor);
            font.draw(batch, text, x + shadowOffsetX, y + shadowOffsetY);
        }
        
        // Render main text
        font.setColor(color);
        font.draw(batch, text, x, y);
        
        // Reset font scale
        font.getData().setScale(1f);
    }
}
