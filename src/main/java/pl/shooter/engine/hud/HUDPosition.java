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
        
        // Apply anchor offset
        Vector2 anchorOffset = getAnchorOffset(viewportWidth, viewportHeight);
        xPos += anchorOffset.x;
        yPos += anchorOffset.y;
        
        // Apply custom offset
        xPos += offsetX * scale;
        yPos += offsetY * scale;
        
        return new Vector2(xPos, yPos);
    }
    
    private float resolveX(float viewportWidth, float scale) {
        if (x instanceof Number) {
            return ((Number) x).floatValue() * scale;
        } else if (x instanceof String) {
            String xStr = ((String) x).toLowerCase();
            switch (xStr) {
                case "left":
                    return 0;
                case "right":
                    return viewportWidth;
                case "center":
                    return viewportWidth / 2f;
                default:
                    return 0;
            }
        }
        return 0;
    }
    
    private float resolveY(float viewportHeight, float scale) {
        if (y instanceof Number) {
            return ((Number) y).floatValue() * scale;
        } else if (y instanceof String) {
            String yStr = ((String) y).toLowerCase();
            switch (yStr) {
                case "top":
                    return viewportHeight;
                case "bottom":
                    return 0;
                case "center":
                    return viewportHeight / 2f;
                default:
                    return viewportHeight;
            }
        }
        return viewportHeight;
    }
    
    private Vector2 getAnchorOffset(float viewportWidth, float viewportHeight) {
        switch (anchor) {
            case TOP_LEFT:
                return new Vector2(0, 0);
            case TOP_CENTER:
                return new Vector2(-viewportWidth / 2f, 0);
            case TOP_RIGHT:
                return new Vector2(-viewportWidth, 0);
            case CENTER_LEFT:
                return new Vector2(0, -viewportHeight / 2f);
            case CENTER:
                return new Vector2(-viewportWidth / 2f, -viewportHeight / 2f);
            case CENTER_RIGHT:
                return new Vector2(-viewportWidth, -viewportHeight / 2f);
            case BOTTOM_LEFT:
                return new Vector2(0, -viewportHeight);
            case BOTTOM_CENTER:
                return new Vector2(-viewportWidth / 2f, -viewportHeight);
            case BOTTOM_RIGHT:
                return new Vector2(-viewportWidth, -viewportHeight);
            default:
                return new Vector2(0, 0);
        }
    }
    
    public Anchor getAnchor() {
        return anchor;
    }
}
