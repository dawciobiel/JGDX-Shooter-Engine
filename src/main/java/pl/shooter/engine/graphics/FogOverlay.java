package pl.shooter.engine.graphics;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

/**
 * Translucent haze drawn over the already-lit scene.
 *
 * <p>Fog is deliberately not particles and not a shader uniform: one full-screen quad after the
 * lighting composite costs a single draw call and leaves {@code lighting.frag} untouched. Drawing it
 * *after* the composite also matters visually — fog inside the scene buffer would be darkened by the
 * night ambient, while real haze keeps glowing in the dark.
 */
public final class FogOverlay implements Disposable {

    private final Texture pixel;
    private final Color color = new Color(0.72f, 0.75f, 0.8f, 0f);

    public FogOverlay() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        this.pixel = new Texture(pixmap);
        pixmap.dispose();
    }

    /**
     * @param density how opaque the haze is, {@code [0..1]}; {@code 0} disables drawing
     */
    public void set(float r, float g, float b, float density) {
        color.set(r, g, b, Math.max(0f, Math.min(1f, density)));
    }

    public boolean isVisible() {
        return color.a > 0f;
    }

    /** Draws the haze into an already-begun batch using a screen-space projection. */
    public void render(SpriteBatch batch, float width, float height) {
        if (!isVisible()) return;
        batch.setColor(color);
        batch.draw(pixel, 0f, 0f, width, height);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void dispose() {
        pixel.dispose();
    }
}
