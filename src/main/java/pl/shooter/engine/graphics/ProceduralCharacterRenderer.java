package pl.shooter.engine.graphics;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import pl.shooter.engine.ecs.components.AnimationComponent;

/**
 * Renders characters using geometric shapes.
 */
public class ProceduralCharacterRenderer implements CharacterRenderer {
    private final Color primaryColor;
    private final Color accentColor;
    private final float baseRadius;
    private final boolean isCircle;
    private final boolean useWeaponGraphic;

    public ProceduralCharacterRenderer(CharacterRendererFactory.ProceduralSettings config) {
        if (config != null) {
            // Copy shared Color constants (Color.valueOf already returns a fresh instance).
            this.primaryColor = config.primaryColor != null ? Color.valueOf(config.primaryColor) : new Color(Color.WHITE);
            this.accentColor = config.accentColor != null ? Color.valueOf(config.accentColor) : new Color(Color.RED);
            this.baseRadius = config.radius > 0 ? config.radius : 16f;
            this.isCircle = config.isCircle;
            this.useWeaponGraphic = config.useWeaponGraphic;
        } else {
            this.primaryColor = new Color(Color.WHITE);
            this.accentColor = new Color(Color.RED);
            this.baseRadius = 16f;
            this.isCircle = true;
            this.useWeaponGraphic = true;
        }
    }

    @Override
    public void render(SpriteBatch batch, ShapeRenderer shapeRenderer, float x, float y, float rotation, AnimationComponent anim, Color tint) {
        if (shapeRenderer == null) return;

        float alpha = tint.a;
        float bob = 0;
        float pulse = 1.0f;

        // Apply visual state feedback
        if (anim != null) {
            if (anim.currentState == AnimationComponent.State.MOVE) {
                bob = MathUtils.sin(anim.stateTime * 15f) * 3f;
            } else if (anim.currentState == AnimationComponent.State.SHOOT) {
                pulse = 1.2f;
            }
        }

        float radius = (baseRadius + bob) * pulse;

        // Draw main body
        shapeRenderer.setColor(primaryColor.r, primaryColor.g, primaryColor.b, primaryColor.a * alpha);
        if (isCircle) {
            shapeRenderer.circle(x, y, radius);
        } else {
            shapeRenderer.rect(x - radius, y - radius, radius * 2, radius * 2);
        }

        if (useWeaponGraphic) {
            // Draw direction indicator (eyes/weapon)
            shapeRenderer.setColor(accentColor.r, accentColor.g, accentColor.b, accentColor.a * alpha);
            float dirX = MathUtils.cosDeg(rotation);
            float dirY = MathUtils.sinDeg(rotation);
            
            // Small "head" or "front" indicator
            shapeRenderer.circle(x + dirX * (radius * 0.7f), y + dirY * (radius * 0.7f), radius * 0.4f);
            
            // Weapon-like line
            shapeRenderer.rectLine(x, y, x + dirX * radius * 1.5f, y + dirY * radius * 1.5f, 4f);
        }
    }
}
