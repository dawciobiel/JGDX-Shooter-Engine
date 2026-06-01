package pl.shooter.engine.events;

import pl.shooter.engine.config.models.dialogue.DialogueNode;

/**
 * Event triggered by the dialogue system during conversations.
 */
public class DialogueEvent implements Event {
    public enum Type {
        STARTED, 
        NODE_CHANGED, 
        OPTION_SELECTED, 
        ENDED
    }

    public final Type type;
    public final String dialogueId;
    public final DialogueNode currentNode;

    public DialogueEvent(Type type, String dialogueId, DialogueNode currentNode) {
        this.type = type;
        this.dialogueId = dialogueId;
        this.currentNode = currentNode;
    }
}
