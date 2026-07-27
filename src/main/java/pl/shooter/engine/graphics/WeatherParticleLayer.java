package pl.shooter.engine.graphics;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

/**
 * Draws a {@link WeatherField} as rain streaks or snow flakes.
 *
 * <p>Both textures are generated procedurally at startup — the effect needs no art assets, the same
 * way {@code LightSystem} builds its radial gradient. One texture is bound per frame and every
 * particle goes through the same batch, so a full storm costs a single draw call worth of state
 * changes.
 */
public final class WeatherParticleLayer implements EnvironmentLayer {

    private static final float STREAK_WIDTH = 2f;
    private static final float STREAK_HEIGHT = 18f;
    private static final float FLAKE_SIZE = 5f;

    private static final Color RAIN_TINT = new Color(0.68f, 0.78f, 1f, 0.45f);
    private static final Color SNOW_TINT = new Color(1f, 1f, 1f, 0.85f);

    private final WeatherField field;
    private final Texture streak;
    private final Texture flake;

    /** Wind used for the streak angle; kept here because it is a drawing concern, not simulation. */
    private float windX = 0f;

    public WeatherParticleLayer(WeatherField field) {
        this.field = field;
        this.streak = createStreak();
        this.flake = createFlake();
    }

    /** Vertical bar, fading out at both ends so a drop has no hard edges. */
    private static Texture createStreak() {
        int height = 16;
        Pixmap pixmap = new Pixmap(1, height, Pixmap.Format.RGBA8888);
        for (int y = 0; y < height; y++) {
            float t = y / (float) (height - 1);
            float alpha = MathUtils.sin(t * MathUtils.PI);
            pixmap.setColor(1f, 1f, 1f, alpha);
            pixmap.drawPixel(0, y);
        }
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        return texture;
    }

    /** Soft round dot. */
    private static Texture createFlake() {
        int size = 8;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        float center = size / 2f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float distance = com.badlogic.gdx.math.Vector2.dst(x + 0.5f, y + 0.5f, center, center);
                float alpha = Math.max(0f, 1f - distance / center);
                pixmap.setColor(1f, 1f, 1f, alpha * alpha);
                pixmap.drawPixel(x, y);
            }
        }
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        return texture;
    }

    /** Horizontal wind, used to slant the streaks in the drawing pass. */
    public void setWind(float windX) {
        this.windX = windX;
    }

    @Override
    public void render(SpriteBatch batch) {
        int count = field.activeCount();
        if (count == 0) return;

        WeatherType type = field.type();
        if (type == WeatherType.RAIN) {
            renderRain(batch, count);
        } else if (type == WeatherType.SNOW) {
            renderSnow(batch, count);
        }
        batch.setColor(Color.WHITE);
    }

    private void renderRain(SpriteBatch batch, int count) {
        batch.setColor(RAIN_TINT);
        // Streaks lean into the wind; 900 px/s is the fall speed the field simulates.
        float tilt = MathUtils.atan2(windX, 900f) * MathUtils.radiansToDegrees;
        for (int i = 0; i < count; i++) {
            batch.draw(streak,
                    field.x(i), field.y(i),
                    STREAK_WIDTH / 2f, 0f,
                    STREAK_WIDTH, STREAK_HEIGHT,
                    1f, 1f,
                    tilt,
                    0, 0, 1, 16,
                    false, false);
        }
    }

    private void renderSnow(SpriteBatch batch, int count) {
        batch.setColor(SNOW_TINT);
        for (int i = 0; i < count; i++) {
            batch.draw(flake, field.x(i), field.y(i), FLAKE_SIZE, FLAKE_SIZE);
        }
    }

    @Override
    public void resize(int width, int height) {
        field.resize(width, height);
    }

    @Override
    public void dispose() {
        streak.dispose();
        flake.dispose();
    }
}
