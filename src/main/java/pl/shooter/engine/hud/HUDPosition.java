package pl.shooter.engine.hud;

import com.badlogic.gdx.math.Vector2;

/**
 * Handles position calculation for HUD elements with anchor support.
 */
public class HUDPosition {
    public enum Anchor {
        TOP_LEFT, TOP_CENTER, TOP_RIGHT,
        CENTER_LEFT, CENTER, CENTER_RIGHT,
        BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT
    }
    
    private final Object x;
    private final Object y;
    private final Anchor anchor;
    private final float offsetX;
    private final float offsetY;
    
    public HUDPosition(Object x, Object y, String anchor, float offsetX, float offsetY) {
        this.x = x;
        this.y = y;
        this.anchor = parseAnchor(anchor);
        this.offsetX = offsetX;
        this.offsetY = offsetY;
    }
    
    private Anchor parseAnchor(String anchorStr) {
        if (anchorStr == null) return Anchor.TOP_LEFT;
        
        switch (anchorStr.toLowerCase().replace("-", "_")) {
            case "top_left":
                return Anchor.TOP_LEFT;
            case "top_center":
                return Anchor.TOP_CENTER;
            case "top_right":
                return Anchor.TOP_RIGHT;
            case "center_left":
                return Anchor.CENTER_LEFT;
            case "center":
                return Anchor.CENTER;
            case "center_right":
                return Anchor.CENTER_RIGHT;
            case "bottom_left":
                return Anchor.BOTTOM_LEFT;
            case "bottom_center":
                return Anchor.BOTTOM_CENTER;
            case "bottom_right":
                return Anchor.BOTTOM_RIGHT;
            default:
                return Anchor.TOP_LEFT;
        }
    }
    
    /**
     * Calculate absolute position based on viewport dimensions and scale.
     */
    public Vector2 calculatePosition(float viewportWidth, float viewportHeight, float scale) {
        float xPos = resolveX(viewportWidth, scale);
        float yPos = resolveY(viewportHeight, scale);
        
        // Apply custom offset
        xPos += offsetX * scale;
        yPos += offsetY * scale;
        
        return new Vector2(xPos, yPos);
    }
    
    /**
     * Calculate relative position within a container (like a panel).
     * This ignores viewport dimensions and anchor adjustments for container-relative positioning.
     */
    public Vector2 calculatePositionRelative(float scale) {
        float xPos;
        float yPos;
        
        if (x instanceof Number) {
            xPos = ((Number) x).floatValue() * scale;
        } else {
            // For relative positioning, treat "left" as 0, "right" as ignored, "center" as ignored
            String xStr = ((String) x).toLowerCase();
            switch (xStr) {
                case "left":
                    xPos = 0;
                    break;
                case "right":
                case "center":
                default:
                    xPos = 0; // Default to left for relative positioning
            }
        }
        
        if (y instanceof Number) {
            yPos = ((Number) y).floatValue() * scale;
        } else {
            // For relative positioning, treat "top" as ignored, "bottom" as 0, "center" as ignored
            String yStr = ((String) y).toLowerCase();
            switch (yStr) {
                case "bottom":
                    yPos = 0;
                    break;
                case "top":
                case "center":
                default:
                    yPos = 0; // Default to bottom for relative positioning
            }
        }
        
        // Apply custom offset
        xPos += offsetX * scale;
        yPos += offsetY * scale;
        
        return new Vector2(xPos, yPos);
    }
    
    private float resolveX(float viewportWidth, float scale) {
        float baseX;
        
        if (x instanceof Number) {
            baseX = ((Number) x).floatValue() * scale;
        } else if (x instanceof String) {
            String xStr = ((String) x).toLowerCase();
            switch (xStr) {
                case "left":
                    baseX = 0;
                    break;
                case "right":
                    baseX = viewportWidth;
                    break;
                case "center":
                    baseX = viewportWidth / 2f;
                    break;
                default:
                    baseX = 0;
            }
        } else {
            baseX = 0;
        }
        
        // Apply anchor adjustment for X
        switch (anchor) {
            case TOP_CENTER:
            case CENTER:
            case BOTTOM_CENTER:
                // Offset from center - baseX is already centered
                break;
            case TOP_RIGHT:
            case CENTER_RIGHT:
            case BOTTOM_RIGHT:
                // Offset from right edge - baseX is distance from right
                baseX = viewportWidth - baseX;
                break;
            case TOP_LEFT:
            case CENTER_LEFT:
            case BOTTOM_LEFT:
            default:
                // Offset from left edge - baseX is distance from left
                break;
        }
        
        return baseX;
    }
    
    private float resolveY(float viewportHeight, float scale) {
        float baseY;
        
        if (y instanceof Number) {
            baseY = ((Number) y).floatValue() * scale;
        } else if (y instanceof String) {
            String yStr = ((String) y).toLowerCase();
            switch (yStr) {
                case "top":
                    baseY = viewportHeight;
                    break;
                case "bottom":
                    baseY = 0;
                    break;
                case "center":
                    baseY = viewportHeight / 2f;
                    break;
                default:
                    baseY = viewportHeight;
            }
        } else {
            baseY = viewportHeight;
        }
        
        // Apply anchor adjustment for Y
        switch (anchor) {
            case CENTER_LEFT:
            case CENTER:
            case CENTER_RIGHT:
                // Already centered vertically, no adjustment needed
                break;
            case BOTTOM_LEFT:
            case BOTTOM_CENTER:
            case BOTTOM_RIGHT:
                // Offset from bottom edge
                baseY = viewportHeight - baseY;
                break;
            case TOP_LEFT:
            case TOP_CENTER:
            case TOP_RIGHT:
            default:
                // Offset from top edge (no adjustment)
                break;
        }
        
        return baseY;
    }
    
    public Anchor getAnchor() {
        return anchor;
    }
}
