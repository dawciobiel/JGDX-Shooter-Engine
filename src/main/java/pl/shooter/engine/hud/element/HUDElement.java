package pl.shooter.engine.hud.element;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.hud.HUDPosition;
import pl.shooter.engine.hud.HUDTemplateEngine;

/**
 * Abstract base class for all HUD elements.
 */
public abstract class HUDElement {
    protected final String id;
    protected final String dataSource;
    protected final HUDPosition position;
    protected boolean visible;
    
    public HUDElement(String id, String dataSource, HUDPosition position) {
        this.id = id;
        this.dataSource = dataSource;
        this.position = position;
        this.visible = true;
    }
    
    /**
     * Render the element.
     * @param player The player entity
     * @param templateEngine Template engine for resolving placeholders
     * @param scale Scaling factor based on viewport height
     */
    public abstract void render(Entity player, HUDTemplateEngine templateEngine, float scale);
    
    /**
     * Set element visibility.
     */
    public void setVisible(boolean visible) {
        this.visible = visible;
    }
    
    /**
     * Check if element is visible.
     */
    public boolean isVisible() {
        return visible;
    }
    
    /**
     * Get element ID.
     */
    public String getId() {
        return id;
    }
    
    /**
     * Get data source.
     */
    public String getDataSource() {
        return dataSource;
    }
    
    /**
     * Get position configuration.
     */
    public HUDPosition getPosition() {
        return position;
    }
}
