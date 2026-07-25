package pl.shooter.engine.narrative.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;

/**
 * Configuration for the dialogue UI style.
 */
public class DialogueUIStyle {
    public Color backgroundColor = new Color(0, 0, 0, 0.8f);
    public Color textColor = new Color(Color.WHITE);
    public Color choiceColor = new Color(Color.CYAN);
    public Color highlightColor = new Color(Color.YELLOW);
    public float padding = 20f;
    public float panelHeight = 150f;
    public String fontPath = "assets/data/fonts/Noto_Sans/static/NotoSans-Regular.ttf";
    // We could add more here, like font sizes, etc.
}
