package pl.shooter.engine.config.models.dialogue;

import java.util.List;

public class DialogueNode {
    public String id;
    public String speaker;
    public String text;
    public DialogueNodeType type;
    public List<DialogueOption> options;
    public List<String> actions;
    public String nextNodeId;
}
