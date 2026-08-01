package pl.shooter.engine.graphics;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;

/**
 * Generates the UI fonts, in one place instead of four.
 * <p>
 * {@code UISystem}, {@code DialogueRenderer}, {@code MenuState} and {@code LoadingState} each carried
 * the same five lines — build a generator, set a size, extend the character set with Polish
 * diacritics, generate, dispose the generator. Only the size genuinely differed: 19 for the HUD, 20
 * for dialogue, 16 for the menu and the loading screen.
 * <p>
 * The copies had already started to drift in a way that could have cost a glyph: three listed the
 * extra characters as {@code ąĄćĆęĘłŁńŃóÓśŚźŹżŻ} and the fourth as {@code ąęćśżźłńóĄĘĆŚŻŹŁŃÓ}. They
 * turned out to be the same eighteen characters in a different order, so nothing was missing — but
 * that was luck, and with one list it cannot happen again.
 * <p>
 * Deciding <em>which</em> font file to use stays with the caller. Three of them fall back to
 * {@link #DEFAULT_PATH} and one to {@code DialogueUIStyle.fontPath}, which is a real, if unused,
 * per-style override; folding that into here would quietly remove it.
 */
public final class FontFactory {

    /** Extra glyphs beyond {@code DEFAULT_CHARS}: without these, Polish text renders with gaps. */
    public static final String POLISH_CHARS = "ąĄćĆęĘłŁńŃóÓśŚźŹżŻ";

    /** The font every screen falls back to when the configuration names none. */
    public static final String DEFAULT_PATH = "assets/data/fonts/Noto_Sans/static/NotoSans-Regular.ttf";

    private FontFactory() {
    }

    /**
     * Builds one font at the given size.
     * <p>
     * The generator is disposed here: it is needed only to produce the font, and holding it costs
     * native memory for nothing. {@code DialogueRenderer} used to keep it as a field for the lifetime
     * of the renderer, disposing it at the end — correct, but longer than necessary.
     *
     * @param path full path to a {@code .ttf}, from the repository root
     * @param size pixel size, in the virtual viewport's units
     */
    public static BitmapFont generate(String path, int size) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal(path));
        try {
            FreeTypeFontGenerator.FreeTypeFontParameter parameter =
                    new FreeTypeFontGenerator.FreeTypeFontParameter();
            parameter.size = size;
            parameter.characters = FreeTypeFontGenerator.DEFAULT_CHARS + POLISH_CHARS;
            return generator.generateFont(parameter);
        } finally {
            generator.dispose();
        }
    }
}
