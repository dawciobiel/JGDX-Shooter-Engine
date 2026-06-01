package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.config.models.dialogue.DialogueNode;
import pl.shooter.engine.config.models.dialogue.DialogueNodeType;

/**
 * Handles input specifically for dialogue options while the game is paused.
 */
public class DialogueInputSystem extends GameSystem {
    private final DialogueSystem dialogueSystem;

    public DialogueInputSystem(EntityManager entityManager, DialogueSystem dialogueSystem) {
        super(entityManager);
        this.dialogueSystem = dialogueSystem;
    }

    @Override
    public void update(float deltaTime) {
        if (!dialogueSystem.isPaused()) return;
        
        DialogueNode node = dialogueSystem.getCurrentNode();
        pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("DialogueInputSystem update, node: {}, type: {}, isWaitingForInput: {}", 
            (node != null ? node.id : "null"), 
            (node != null ? node.type : "null"), 
            dialogueSystem.isWaitingForInput());

        if (node != null && node.type == DialogueNodeType.INPUT) {
            if (!dialogueSystem.isWaitingForInput()) {
                pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Triggering getTextInput for node: {}", node.id);
                Gdx.input.getTextInput(new com.badlogic.gdx.Input.TextInputListener() {
                    @Override
                    public void input(String text) { 
                        pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Input received: {}", text);
                        dialogueSystem.handleTextInput(text); 
                    }
                    @Override
                    public void canceled() { 
                        pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Input canceled");
                        dialogueSystem.cancelDialogue(); 
                    }
                }, "Wprowadź ilość amunicji", "", "Ilość");
            }
            return;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue Input: NUM_1 pressed");
            dialogueSystem.selectOption(0);
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue Input: NUM_2 pressed");
            dialogueSystem.selectOption(1);
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue Input: NUM_3 pressed");
            dialogueSystem.selectOption(2);
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue Input: NUM_4 pressed");
            dialogueSystem.selectOption(3);
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue Input: SPACE pressed, calling advance()");
            dialogueSystem.advance();
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue Input: ESCAPE pressed, calling cancel()");
            dialogueSystem.cancelDialogue();
        }
    }
}
