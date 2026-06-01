package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.DialogueComponent;
import pl.shooter.engine.ecs.components.InteractableComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.events.DialogueEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.InteractionEvent;
import pl.shooter.engine.narrative.DialogueService;
import pl.shooter.engine.config.models.dialogue.Dialogue;
import pl.shooter.engine.config.models.dialogue.DialogueNode;
import pl.shooter.engine.config.models.dialogue.DialogueNodeType;

import java.util.List;

/**
 * Orchestrates dialogue flow and triggers.
 */
public class DialogueSystem extends GameSystem {
    private final EventBus eventBus;
    private final DialogueService dialogueService;
    
    private String activeDialogueId;
    private DialogueNode currentNode;
    private boolean isPaused = false;
    private boolean isWaitingForInput = false;
    private final StringBuilder currentInputText = new StringBuilder();
    private final java.util.Set<String> cooldownEntities = new java.util.HashSet<>();

    public DialogueSystem(EntityManager entityManager, EventBus eventBus, DialogueService dialogueService) {
        super(entityManager);
        this.eventBus = eventBus;
        this.dialogueService = dialogueService;
        
        // Listen for interaction events to start dialogues manually
        this.eventBus.subscribe(InteractionEvent.class, this::handleInteraction);
    }

    @Override
    public void update(float deltaTime) {
        if (activeDialogueId == null) {
            checkTriggers();
        }
    }

    private void handleInteraction(InteractionEvent event) {
        if (event.type == InteractableComponent.Type.DIALOGUE && event.targetId != null) {
            startDialogue(event.targetId, true); 
        }
    }

    private void checkTriggers() {
        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class);
        List<Entity> dialogueEntities = entityManager.getEntitiesWithComponents(DialogueComponent.class, TransformComponent.class);

        if (players.isEmpty() || dialogueEntities.isEmpty()) return;

        for (Entity player : players) {
            TransformComponent pt = entityManager.getComponent(player, TransformComponent.class);

            for (Entity dialogueEntity : dialogueEntities) {
                DialogueComponent dc = entityManager.getComponent(dialogueEntity, DialogueComponent.class);
                String entityId = String.valueOf(dialogueEntity.getId());
                
                TransformComponent dt = entityManager.getComponent(dialogueEntity, TransformComponent.class);
                float dx = pt.x - dt.x;
                float dy = pt.y - dt.y;
                float distSq = dx * dx + dy * dy;
                float radiusSq = dc.autoStartRadius * dc.autoStartRadius;

                if (distSq > radiusSq) {
                    cooldownEntities.remove(entityId);
                    continue;
                }

                if (cooldownEntities.contains(entityId)) continue;
                if (dc.completed && !dc.repeat) continue;
                if (!dc.autoStart) continue;

                if (distSq < radiusSq) {
                    startDialogue(dc.dialogueId, dc.pauseGame);
                    cooldownEntities.add(entityId);
                    if (!dc.repeat) {
                        dc.completed = true;
                    }
                    return;
                }
            }
        }
    }

    public void startDialogue(String dialogueId, boolean pauseGame) {
        pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("DialogueSystem: Starting dialogue {}", dialogueId);
        Dialogue dialogue = dialogueService.getDialogue(dialogueId);
        if (dialogue != null) {
            // Reset player velocity
            List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, VelocityComponent.class);
            for (Entity player : players) {
                VelocityComponent vc = entityManager.getComponent(player, VelocityComponent.class);
                vc.vx = 0;
                vc.vy = 0;
            }

            activeDialogueId = dialogueId;
            currentNode = dialogue.nodes.get(dialogue.startNodeId);
            this.isPaused = pauseGame;
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("DialogueSystem: Transitioned to start node: {}", currentNode.id);
            eventBus.publish(new DialogueEvent(DialogueEvent.Type.STARTED, dialogueId, currentNode));
        }
    }

    public void selectOption(int index) {
        if (currentNode == null || currentNode.options == null || index >= currentNode.options.size()) return;
        
        String nextNodeId = currentNode.options.get(index).nextNodeId;
        advanceToNode(nextNodeId);
    }

    public void handleTextInput(String input) {
        if (currentNode == null || currentNode.type != DialogueNodeType.INPUT) return;
        pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue node {} processing input: {}", currentNode.id, input);
        isWaitingForInput = false;
        currentInputText.setLength(0);
        advance();
    }

    public void appendInputChar(char c) {
        if (currentNode == null || currentNode.type != DialogueNodeType.INPUT) return;
        currentInputText.append(c);
    }

    public void backspaceInput() {
        if (currentNode == null || currentNode.type != DialogueNodeType.INPUT) return;
        if (currentInputText.length() > 0) {
            currentInputText.deleteCharAt(currentInputText.length() - 1);
        }
    }

    public String getCurrentInputText() {
        return currentInputText.toString();
    }

    public void submitInput() {
        if (currentNode == null || currentNode.type != DialogueNodeType.INPUT) return;
        handleTextInput(currentInputText.toString());
    }

    public void advance() {
        if (currentNode == null) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue advance failed: currentNode is null");
            return;
        }
        
        // Cannot advance via 'advance' command on CHOICE nodes
        if (currentNode.type == DialogueNodeType.CHOICE) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Cannot advance CHOICE node via Enter.");
            return;
        }

        pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Advancing dialogue from node: {}. NextNodeId: {}", currentNode.id, currentNode.nextNodeId);
        if (currentNode.nextNodeId != null) {
            advanceToNode(currentNode.nextNodeId);
        } else if (currentNode.options == null || currentNode.options.isEmpty()) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("No next node or options, ending dialogue.");
            endDialogue();
        }
    }

    private void advanceToNode(String nodeId) {
        Dialogue dialogue = dialogueService.getDialogue(activeDialogueId);
        if (dialogue != null && nodeId != null) {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Advancing to node: {}", nodeId);
            currentNode = dialogue.nodes.get(nodeId);
            if (currentNode != null) {
                pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Transitioned to node: {} of type: {}", currentNode.id, currentNode.type);
                eventBus.publish(new DialogueEvent(DialogueEvent.Type.NODE_CHANGED, activeDialogueId, currentNode));
            } else {
                pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Node not found: {}", nodeId);
                endDialogue();
            }
        } else {
            pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue or nodeId is null. Ending.");
            endDialogue();
        }
    }

    private void endDialogue() {
        pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("DialogueSystem: Ending dialogue {}", activeDialogueId);
        eventBus.publish(new DialogueEvent(DialogueEvent.Type.ENDED, activeDialogueId, null));
        activeDialogueId = null;
        currentNode = null;
        isPaused = false;
        isWaitingForInput = false;
        currentInputText.setLength(0);
    }
    
    public void cancelDialogue() {
        endDialogue();
    }
    
    public boolean isDialogueActive() {
        return activeDialogueId != null;
    }
    
    public boolean isPaused() {
        return isPaused;
    }
    
    public boolean isWaitingForInput() {
        return isWaitingForInput;
    }

    public void setWaitingForInput(boolean waiting) {
        this.isWaitingForInput = waiting;
    }

    public DialogueNode getCurrentNode() {
        return currentNode;
    }
}
