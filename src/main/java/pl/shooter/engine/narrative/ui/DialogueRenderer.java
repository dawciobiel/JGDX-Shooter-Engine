package pl.shooter.engine.narrative.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.Viewport;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.models.dialogue.DialogueNode;
import pl.shooter.engine.config.models.dialogue.DialogueNodeType;
import pl.shooter.engine.ecs.systems.DialogueSystem;
import pl.shooter.engine.narrative.I18nService;

/**
 * Handles the rendering of the dialogue UI using FreeType for TTF support.
 */
public class DialogueRenderer {
    private final DialogueSystem dialogueSystem;
    private final I18nService i18nService;
    private final DialogueUIStyle style;
    private final AssetService assetService;
    private final BitmapFont font;
    private final FreeTypeFontGenerator generator;
    private float cursorBlinkTimer = 0f;
public DialogueRenderer(DialogueSystem dialogueSystem, I18nService i18nService, AssetService assetService, DialogueUIStyle style, pl.shooter.engine.config.models.RenderingConfig renderingConfig) {
    this.dialogueSystem = dialogueSystem;
    this.i18nService = i18nService;
    this.assetService = assetService;
    this.style = style;

    // Prefer font path from renderingConfig (map specific), fallback to style (default)
    String fontPath = (renderingConfig != null && renderingConfig.getUi().dialogueFontPath != null) 
                      ? "assets/" + renderingConfig.getUi().dialogueFontPath 
                      : style.fontPath;

    this.generator = new FreeTypeFontGenerator(Gdx.files.internal(fontPath));
    FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
    parameter.size = 20;
    parameter.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "ąęćśżźłńóĄĘĆŚŻŹŁŃÓ";
    this.font = generator.generateFont(parameter);
}

    public void render(SpriteBatch batch, ShapeRenderer shapeRenderer, Viewport viewport) {
        if (!dialogueSystem.isDialogueActive()) return;

        DialogueNode node = dialogueSystem.getCurrentNode();
        if (node == null) return;

        float dt = Gdx.graphics.getDeltaTime();
        cursorBlinkTimer += dt;

        float vw = viewport.getWorldWidth();
        float vh = viewport.getWorldHeight();

        // Draw Dimming Overlay
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0, 0, 0, 0.2f);
        shapeRenderer.rect(0, 0, vw, vh);

        // 1. Draw Background Panel
        shapeRenderer.setColor(style.backgroundColor);
        shapeRenderer.rect(0, 0, vw, style.panelHeight);

        // 2. Input box background (only for INPUT nodes)
        if (node.type == DialogueNodeType.INPUT) {
            float boxX = style.padding;
            float boxY = style.panelHeight * 0.35f - 4f;
            float boxW = vw - style.padding * 2;
            float boxH = 28f;
            shapeRenderer.setColor(0.1f, 0.1f, 0.1f, 0.9f);
            shapeRenderer.rect(boxX, boxY, boxW, boxH);
            shapeRenderer.setColor(style.choiceColor.r, style.choiceColor.g, style.choiceColor.b, 0.6f);
            // border lines (manual rect outline)
            shapeRenderer.rect(boxX, boxY, boxW, 1f);
            shapeRenderer.rect(boxX, boxY + boxH - 1f, boxW, 1f);
            shapeRenderer.rect(boxX, boxY, 1f, boxH);
            shapeRenderer.rect(boxX + boxW - 1f, boxY, 1f, boxH);
        }

        shapeRenderer.end();

        // 3. Draw Text
        batch.begin();
        font.setColor(style.textColor);
        font.draw(batch, i18nService.get(node.text), style.padding, style.panelHeight - style.padding);

        if (node.type == DialogueNodeType.INPUT) {
            // Typed text + blinking cursor
            String typed = dialogueSystem.getCurrentInputText();
            boolean showCursor = (cursorBlinkTimer % 1.0f) < 0.5f;
            String display = typed + (showCursor ? "|" : " ");
            font.setColor(style.choiceColor);
            font.draw(batch, display, style.padding + 6f, style.panelHeight * 0.35f + 18f);

            // Hint
            font.setColor(Color.GRAY);
            font.draw(batch, i18nService.get("DIALOGUE_TEXT_INPUT_HINT"), style.padding, style.padding);
        } else {
            // 4. Draw Options if type is CHOICE
            if (node.options != null) {
                float y = style.panelHeight - style.padding * 2;
                for (int i = 0; i < node.options.size(); i++) {
                    y -= 20;
                    font.setColor(style.choiceColor);
                    font.draw(batch, (i + 1) + ". " + i18nService.get(node.options.get(i).text), style.padding * 2, y);
                }
            }

            // 5. Hint
            font.setColor(Color.GRAY);
            font.draw(batch, i18nService.get("DIALOGUE_INPUT_HINT"), style.padding, style.padding);
        }

        batch.end();
    }
    
    public void dispose() {
        font.dispose();
        generator.dispose();
    }
}
