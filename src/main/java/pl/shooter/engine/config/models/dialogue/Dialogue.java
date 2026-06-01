package pl.shooter.engine.config.models.dialogue;

import java.util.Map;

public class Dialogue {
    public String id;
    public Map<String, DialogueNode> nodes;
    public String startNodeId;
}
