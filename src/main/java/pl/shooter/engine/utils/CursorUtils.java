package pl.shooter.engine.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Cursor;

/**
 * Centralized utility to manage cursor visibility across game states.
 */
public class CursorUtils {

    public static void showSystemCursor() {
        Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
    }

    public static void hideSystemCursor() {
        Gdx.graphics.setSystemCursor(Cursor.SystemCursor.None);
    }
}
