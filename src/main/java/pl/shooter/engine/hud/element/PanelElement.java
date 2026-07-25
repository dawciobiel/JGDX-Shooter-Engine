package pl.shooter.engine.hud.element;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.hud.HUDPosition;
import pl.shooter.engine.hud.HUDTemplateEngine;

/**
 * Panel element - container with background and child elements.
 */
public class PanelElement extends HUDElement {
    private final float width;
    private final float height;
    private final Color backgroundColor;
    private final List<HUDElement> childElements;
    
    public PanelElement(String id, String dataSource, HUDPosition position,
                       float width, float height, String backgroundColor) {
        super(id, dataSource, position);
        this.width = width;
        this.height = height;
        this.backgroundColor = Color.valueOf(backgroundColor);
        this.childElements = new ArrayList<>();
    }
    
    public void addChild(HUDElement element) {
        childElements.add(element);
    }

    /**
     * Propagate the active weapon to child weapon-icon elements. Needed because the
     * top-level HUD update loop does not recurse into panels, so icons nested inside a
     * panel would otherwise never get their texture set.
     */
    public void updateChildWeaponTextures(WeaponComponent weapon) {
        for (HUDElement child : childElements) {
            if (child instanceof IconElement icon && "player.weapon".equals(icon.getDataSource())) {
                icon.updateTexture(weapon);
            }
        }
    }
    
    @Override
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale) {
        // Simplified - will be implemented with proper context
    }
    
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale,
                      SpriteBatch batch, BitmapFont font, ShapeRenderer shapeRenderer,
                      float viewportWidth, float viewportHeight) {
        if (!visible) return;
        
        var pos = position.calculatePosition(viewportWidth, viewportHeight, scale);
        float scaledWidth = width * scale;
        float scaledHeight = height * scale;

        // Render background with alpha blending
        boolean wasBatchActive = batch.isDrawing();
        if (wasBatchActive) {
            batch.end();
        }
        
        shapeRenderer.setProjectionMatrix(batch.getProjectionMatrix());
        
        com.badlogic.gdx.Gdx.gl.glEnable(GL20.GL_BLEND);
        com.badlogic.gdx.Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        
        shapeRenderer.begin(com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(backgroundColor);
        shapeRenderer.rect(pos.x, pos.y, scaledWidth, scaledHeight);
        shapeRenderer.end();
        
        com.badlogic.gdx.Gdx.gl.glDisable(GL20.GL_BLEND);
        
        if (wasBatchActive) {
            batch.begin();
        }
        
        // Render child elements with relative positioning
        for (HUDElement child : childElements) {
            if (child instanceof TextElement) {
                ((TextElement) child).render(player, templateEngine, scale, batch, font, 
                                              viewportWidth, viewportHeight, pos.x, pos.y);
            } else if (child instanceof TextGroupElement) {
                ((TextGroupElement) child).render(player, templateEngine, scale, batch, font,
                                                  viewportWidth, viewportHeight, pos.x, pos.y);
            } else if (child instanceof IconElement) {
                ((IconElement) child).render(player, templateEngine, scale, batch, 
                                              viewportWidth, viewportHeight, pos.x, pos.y);
            }
            // Add other element types as needed
        }
    }
}
