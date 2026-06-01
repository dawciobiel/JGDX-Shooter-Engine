package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.config.models.dialogue.DialogueNode;
import pl.shooter.engine.config.models.dialogue.DialogueNodeType;
import pl.shooter.engine.logging.EngineLoggers;

/**
 * Handles input for dialogue nodes while the game is paused.
 *
 * <p>For CHOICE / INFO nodes key polling is used (NUM_1–NUM_4, SPACE/ENTER, ESC).</p>
 *
 * <p>For INPUT nodes a temporary {@link InputAdapter} is installed via
 * {@link Gdx#input Gdx.input.setInputProcessor()}.
 * {@code keyTyped(char)} is the only cross-platform API in LibGDX that delivers
 * the final OS-resolved character — it works correctly on Linux (X11/Wayland),
 * macOS and Windows regardless of keyboard layout, dead keys or IME.</p>
 */
public class DialogueInputSystem extends GameSystem {

    private final DialogueSystem dialogueSystem;

    /** The adapter installed while an INPUT node is active. */
    private InputProcessor textAdapter = null;

    /** InputProcessor that was active before we installed our own. */
    private InputProcessor previousProcessor = null;

    public DialogueInputSystem(EntityManager entityManager, DialogueSystem dialogueSystem) {
        super(entityManager);
        this.dialogueSystem = dialogueSystem;
    }

    // -------------------------------------------------------------------------
    // GameSystem lifecycle
    // -------------------------------------------------------------------------

    @Override
    public void update(float deltaTime) {
        if (!dialogueSystem.isPaused()) {
            // If the dialogue ended while we had the processor installed, clean up.
            uninstallTextAdapter();
            return;
        }

        DialogueNode node = dialogueSystem.getCurrentNode();
        if (node == null) {
            uninstallTextAdapter();
            return;
        }

        if (node.type == DialogueNodeType.INPUT) {
            // Ensure our text adapter is active.
            if (textAdapter == null) {
                installTextAdapter();
            }
            // All character capture is handled by the adapter's callbacks.
            return;
        }

        // Not an INPUT node — make sure we didn't leave an adapter lingering.
        uninstallTextAdapter();

        // --- CHOICE / INFO node: poll for key presses ---
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) {
            dialogueSystem.selectOption(0);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
            dialogueSystem.selectOption(1);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
            dialogueSystem.selectOption(2);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) {
            dialogueSystem.selectOption(3);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            dialogueSystem.advance();
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            dialogueSystem.cancelDialogue();
        }
    }

    // -------------------------------------------------------------------------
    // InputAdapter management
    // -------------------------------------------------------------------------

    /**
     * Installs a temporary {@link InputAdapter} that captures free-form text input.
     * The previous {@link InputProcessor} is saved and restored when the adapter
     * is later removed.
     */
    private void installTextAdapter() {
        previousProcessor = Gdx.input.getInputProcessor();

        textAdapter = new InputAdapter() {

            /**
             * Called by LibGDX with the OS-resolved character for the pressed key.
             * This correctly handles layouts, Shift, AltGr, dead keys, and
             * accented / special characters on all supported platforms.
             */
            @Override
            public boolean keyTyped(char character) {
                // Ignore control characters (below 0x20), but allow printable
                // unicode and characters with code points above 127 (e.g. Polish).
                if (character < ' ') {
                    return false; // ENTER / BACKSPACE are handled in keyDown()
                }
                dialogueSystem.appendInputChar(character);
                return true;
            }

            @Override
            public boolean keyDown(int keycode) {
                switch (keycode) {
                    case Input.Keys.ENTER:
                    case Input.Keys.NUMPAD_ENTER:
                        EngineLoggers.ENGINE.debug(
                                "DialogueInputSystem: submitting inline input: \"{}\"",
                                dialogueSystem.getCurrentInputText());
                        // Uninstall before submit so the adapter is gone before
                        // DialogueSystem fires its NODE_CHANGED / ENDED events.
                        uninstallTextAdapter();
                        dialogueSystem.submitInput();
                        return true;

                    case Input.Keys.BACKSPACE:
                        dialogueSystem.backspaceInput();
                        return true;

                    case Input.Keys.ESCAPE:
                        uninstallTextAdapter();
                        dialogueSystem.cancelDialogue();
                        return true;

                    default:
                        return false;
                }
            }
        };

        Gdx.input.setInputProcessor(textAdapter);
        EngineLoggers.ENGINE.debug("DialogueInputSystem: text InputAdapter installed.");
    }

    /**
     * Removes the text {@link InputAdapter} and restores whatever processor was
     * active before. Safe to call multiple times.
     */
    private void uninstallTextAdapter() {
        if (textAdapter == null) return;

        Gdx.input.setInputProcessor(previousProcessor);
        textAdapter = null;
        previousProcessor = null;
        EngineLoggers.ENGINE.debug("DialogueInputSystem: text InputAdapter removed.");
    }
}
