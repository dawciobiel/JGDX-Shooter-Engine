package pl.shooter.engine.graphics;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

/**
 * A full-viewport environmental layer drawn as part of the scene — precipitation today, animated
 * backgrounds (parallax, moving grass, water) later.
 *
 * <p>Layers are drawn inside the scene frame buffer in **screen space**: the caller sets a 1:1
 * projection before {@link #render(SpriteBatch)}, so implementations work in pixels from the bottom
 * left of the viewport and do not deal with the camera. Being inside the frame buffer means the
 * lighting pass modulates them, which is what makes rain go dark at night.
 *
 * <p>Simulation belongs in a system that the engine can freeze; a layer only draws. Keeping that
 * split is what makes the pause (help overlay, end-of-map summary) stop the rain instead of leaving
 * it running behind the panel.
 */
public interface EnvironmentLayer extends Disposable {

    /** Draws the layer into an already-begun batch using a screen-space projection. */
    void render(SpriteBatch batch);

    /** Called when the viewport changes so the layer can rescale its extent. */
    default void resize(int width, int height) {
    }

    @Override
    default void dispose() {
    }
}
