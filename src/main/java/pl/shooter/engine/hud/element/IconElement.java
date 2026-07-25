package pl.shooter.engine.hud.element;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.hud.HUDPosition;
import pl.shooter.engine.hud.HUDTemplateEngine;

/**
 * Icon element - renders texture images (e.g., weapon icons).
 */
public class IconElement extends HUDElement {
    private final float size;
    private final String defaultIcon;
    private final Color tint;
    private final boolean preserveAspectRatio;
    
    private final AssetService assetService;
    private Texture cachedTexture;
    private String lastWeaponId;
    
    public IconElement(String id, String dataSource, HUDPosition position, float size,
                      String defaultIcon, String tint, boolean preserveAspectRatio,
                      AssetService assetService) {
        super(id, dataSource, position);
        this.size = size;
        this.defaultIcon = defaultIcon;
        this.tint = Color.valueOf(tint);
        this.preserveAspectRatio = preserveAspectRatio;
        this.assetService = assetService;
    }
    
    /**
     * Update cached texture based on current weapon.
     * Called externally by HUDLayoutManager.
     */
    public void updateTexture(WeaponComponent weapon) {
        if (weapon == null) {
            cachedTexture = null;
            lastWeaponId = null;
            return;
        }
        
        String weaponId = weapon.id;
        if (lastWeaponId == null || !lastWeaponId.equals(weaponId)) {
            lastWeaponId = weaponId;
            cachedTexture = loadWeaponTexture(weapon);
        }
    }
    
    @Override
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale) {
        // Simplified - will be implemented with proper context
    }
    
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale,
                      SpriteBatch batch, float viewportWidth, float viewportHeight) {
        if (!visible) return;
        
        // Use cached texture or default
        Texture texture = cachedTexture;
        if (texture == null && defaultIcon != null) {
            texture = assetService.getTexture(resolveDefaultIcon());
        }
        
        if (texture == null) return;
        
        var pos = position.calculatePosition(viewportWidth, viewportHeight, scale);
        float scaledSize = size * scale;
        
        // Calculate dimensions with aspect ratio preservation
        float drawWidth = scaledSize;
        float drawHeight = scaledSize;
        
        if (preserveAspectRatio) {
            float aspect = (float) texture.getWidth() / texture.getHeight();
            if (aspect > 1f) {
                drawWidth = scaledSize;
                drawHeight = scaledSize / aspect;
            } else {
                drawWidth = scaledSize * aspect;
                drawHeight = scaledSize;
            }
        }
        
        // Center the icon at the position
        float x = pos.x - drawWidth / 2f;
        float y = pos.y - drawHeight / 2f;
        
        batch.setColor(tint);
        batch.draw(texture, x, y, drawWidth, drawHeight);
        batch.setColor(Color.WHITE);
    }
    
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale,
                      SpriteBatch batch, float viewportWidth, float viewportHeight,
                      float panelX, float panelY) {
        if (!visible) return;
        
        // Use cached texture or default
        Texture texture = cachedTexture;
        if (texture == null && defaultIcon != null) {
            texture = assetService.getTexture(resolveDefaultIcon());
        }
        
        if (texture == null) return;
        
        var pos = position.calculatePositionRelative(scale);
        float scaledSize = size * scale;
        
        // Calculate absolute position by adding panel position
        float absoluteX = panelX + pos.x;
        float absoluteY = panelY + pos.y;

        // Calculate dimensions with aspect ratio preservation
        float drawWidth = scaledSize;
        float drawHeight = scaledSize;
        
        if (preserveAspectRatio) {
            float aspect = (float) texture.getWidth() / texture.getHeight();
            if (aspect > 1f) {
                drawWidth = scaledSize;
                drawHeight = scaledSize / aspect;
            } else {
                drawWidth = scaledSize * aspect;
                drawHeight = scaledSize;
            }
        }
        
        // Panel children are anchored by their corner (not centered), so draw from the position.
        float x = absoluteX;
        float y = absoluteY;
        
        batch.setColor(tint);
        batch.draw(texture, x, y, drawWidth, drawHeight);
        batch.setColor(Color.WHITE);
    }
    
    private Texture loadWeaponTexture(WeaponComponent weapon) {
        if (weapon.iconPath == null) return null;
        
        String iconPath = weapon.iconPath;
        
        if (!iconPath.contains("assets/")) {
            iconPath = assetService.resolveUIAsset(iconPath);
            if (iconPath == null) {
                iconPath = assetService.resolveUIAsset("icons/" + weapon.iconPath);
            }
        }
        
        if (iconPath != null) {
            return assetService.getTexture(iconPath);
        }

        return null;
    }

    /** Resolve the default-icon path via the UI resolver ("icons/default.png" -> "assets/ui/icons/default.png"). */
    private String resolveDefaultIcon() {
        if (defaultIcon == null) return null;
        if (defaultIcon.contains("assets/")) return defaultIcon;
        String resolved = assetService.resolveUIAsset(defaultIcon);
        return resolved != null ? resolved : defaultIcon;
    }

    public void clearCache() {
        cachedTexture = null;
        lastWeaponId = null;
    }
}
