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
    private boolean isWaitingForInput = false;

    public DialogueInputSystem(EntityManager entityManager, DialogueSystem dialogueSystem) {
        super(entityManager);
        this.dialogueSystem = dialogueSystem;
    }

    @Override
    public void update(float deltaTime) {
        if (!dialogueSystem.isPaused()) {
            isWaitingForInput = false;
            return;
        }
        
        DialogueNode node = dialogueSystem.getCurrentNode();
        if (node != null && node.type == pl.shooter.engine.config.models.dialogue.DialogueNodeType.INPUT) {
            if (!isWaitingForInput) {
                isWaitingForInput = true;
                Gdx.input.getTextInput(new com.badlogic.gdx.Input.TextInputListener() {
                    @Override
                    public void input(String text) { 
                        isWaitingForInput = false;
                        dialogueSystem.handleTextInput(text); 
                    }
                    @Override
                    public void canceled() { 
                        isWaitingForInput = false;
                        dialogueSystem.cancelDialogue(); 
                    }
                }, "Wprowadź ilość amunicji", "", "Ilość");
            }
            return;
        }

        // Reset flag if we move away from INPUT node
        isWaitingForInput = false;

        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) {
            dialogueSystem.selectOption(0);
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
            dialogueSystem.selectOption(1);
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
            dialogueSystem.selectOption(2);
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) {
            dialogueSystem.selectOption(3);
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            dialogueSystem.advance();
        }
        else if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            dialogueSystem.cancelDialogue();
        }
    }
}
