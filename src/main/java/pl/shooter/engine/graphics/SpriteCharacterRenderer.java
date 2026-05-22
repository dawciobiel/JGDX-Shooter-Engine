package pl.shooter.engine.graphics;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.ecs.components.AnimationComponent;

/**
 * Renders characters using sprite animations from a TextureAtlas.
 */
public class SpriteCharacterRenderer implements CharacterRenderer {
    private final CharacterRendererFactory.SpriteSettings settings;
    private final TextureRegion staticRegion;

    public SpriteCharacterRenderer(CharacterRendererFactory.SpriteSettings settings, AssetService assetService) {
        if (settings == null) {
            throw new IllegalArgumentException("SpriteSettings cannot be null");
        }
        if (settings.atlasPath == null || settings.atlasPath.isEmpty()) {
            throw new IllegalStateException("Sprite renderer requires 'atlasPath' in properties.");
        }
        if (settings.regionName == null || settings.regionName.isEmpty()) {
            throw new IllegalStateException("Sprite renderer requires 'regionName' in properties.");
        }
        this.settings = settings;

        // Fast-Fail check: resolve path and get region
        String resolvedPath = assetService.resolvePath(settings.atlasPath, "sprites");
        if (resolvedPath == null) {
            throw new IllegalStateException("TextureAtlas file not found: " + settings.atlasPath);
        }
        
        // Retrieve static texture region (throws exception if missing)
        this.staticRegion = assetService.getAtlasRegion(resolvedPath, settings.regionName);
    }

    @Override
    public void render(SpriteBatch batch, ShapeRenderer shapeRenderer, float x, float y, float rotation, AnimationComponent anim, Color tint) {
        if (batch == null) return;
        
        TextureRegion frame = null;
        float drawWidth = settings.width;
        float drawHeight = settings.height;

        if (anim != null) {
            frame = anim.getCurrentKeyFrame();
            if (anim.width > 0) drawWidth = anim.width;
            if (anim.height > 0) drawHeight = anim.height;
        }

        if (frame == null) {
            frame = staticRegion;
        }

        if (frame != null) {
            // Apply scale for projectiles (e.g. bullets are often PROJECTILE role)
            // Since we don't have direct access to Entity here, we rely on settings
            // If the region name contains bullet, double it.
            float scale = 1.0f;
            if (settings.regionName != null && (settings.regionName.contains("bullet") || settings.atlasPath.contains("bullet"))) {
                scale = 2.0f;
            }

            batch.setColor(tint);
            // Draw centered, with rotation (compensating for rotation offset in assets)
            batch.draw(frame, 
                x - (drawWidth * scale) / 2, y - (drawHeight * scale) / 2, 
                (drawWidth * scale) / 2, (drawHeight * scale) / 2, 
                drawWidth * scale, drawHeight * scale, 
                1, 1, rotation + settings.rotationOffset);
        }
    }
}
