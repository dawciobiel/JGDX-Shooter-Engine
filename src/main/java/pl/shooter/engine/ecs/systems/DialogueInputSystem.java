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
        if (node != null && node.type == pl.shooter.engine.config.models.dialogue.DialogueNodeType.INPUT) {
            Gdx.input.getTextInput(new com.badlogic.gdx.Input.TextInputListener() {
                @Override
                public void input(String text) { dialogueSystem.handleTextInput(text); }
                @Override
                public void canceled() { dialogueSystem.cancelDialogue(); }
            }, "Wprowadź ilość amunicji", "", "Ilość");
            return;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue option 1 selected");
            dialogueSystem.selectOption(0);
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue option 2 selected");
            dialogueSystem.selectOption(1);
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue option 3 selected");
            dialogueSystem.selectOption(2);
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue option 4 selected");
            dialogueSystem.selectOption(3);
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue advance selected");
            dialogueSystem.advance();
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue cancelled by user");
            dialogueSystem.cancelDialogue();
        }
    }
}
