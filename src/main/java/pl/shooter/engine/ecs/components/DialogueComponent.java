package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Attaches a dialogue tree to an entity.
 */
public class DialogueComponent implements Component {
    public String dialogueId;
    public boolean autoStart = false;
    public float autoStartRadius = 60f;
    public boolean repeat = true;
    public boolean completed = false;
    public boolean pauseGame = true;

    public DialogueComponent() {}

    public DialogueComponent(String dialogueId) {
        this.dialogueId = dialogueId;
    }
}
