package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.DialogueComponent;
import pl.shooter.engine.ecs.components.InteractableComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.events.DialogueEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.InteractionEvent;
import pl.shooter.engine.narrative.DialogueService;
import pl.shooter.engine.config.models.dialogue.Dialogue;
import pl.shooter.engine.config.models.dialogue.DialogueNode;

import java.util.List;

/**
 * Orchestrates dialogue flow and triggers.
 */
public class DialogueSystem extends GameSystem {
    private final EventBus eventBus;
    private final DialogueService dialogueService;
    
    private String activeDialogueId;
    private DialogueNode currentNode;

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
            startDialogue(event.targetId);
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
                if (dc.completed && !dc.repeat) continue;
                if (!dc.autoStart) continue;

                TransformComponent dt = entityManager.getComponent(dialogueEntity, TransformComponent.class);

                float dx = pt.x - dt.x;
                float dy = pt.y - dt.y;
                float distSq = dx * dx + dy * dy;

                if (distSq < dc.autoStartRadius * dc.autoStartRadius) {
                    startDialogue(dc.dialogueId);
                    // Mark as completed if it's auto-start and not repeating
                    if (!dc.repeat) {
                        dc.completed = true;
                    }
                    return;
                }
            }
        }
    }

    public void startDialogue(String dialogueId) {
        Dialogue dialogue = dialogueService.getDialogue(dialogueId);
        if (dialogue != null) {
            activeDialogueId = dialogueId;
            currentNode = dialogue.nodes.get(dialogue.startNodeId);
            eventBus.publish(new DialogueEvent(DialogueEvent.Type.STARTED, dialogueId, currentNode));
        }
    }

    public void selectOption(int index) {
        if (currentNode == null || currentNode.options == null || index >= currentNode.options.size()) return;
        
        String nextNodeId = currentNode.options.get(index).nextNodeId;
        advanceToNode(nextNodeId);
    }

    public void advance() {
        if (currentNode == null) return;
        if (currentNode.nextNodeId != null) {
            advanceToNode(currentNode.nextNodeId);
        } else if (currentNode.options == null || currentNode.options.isEmpty()) {
            endDialogue();
        }
    }

    private void advanceToNode(String nodeId) {
        Dialogue dialogue = dialogueService.getDialogue(activeDialogueId);
        if (dialogue != null && nodeId != null) {
            currentNode = dialogue.nodes.get(nodeId);
            if (currentNode != null) {
                eventBus.publish(new DialogueEvent(DialogueEvent.Type.NODE_CHANGED, activeDialogueId, currentNode));
                
                // Trigger actions associated with the node
                if (currentNode.actions != null) {
                    for (String action : currentNode.actions) {
                        // Actions can be handled by other systems listening to DialogueEvent or custom events
                        pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Dialogue Action: {}", action);
                    }
                }
            } else {
                endDialogue();
            }
        } else {
            endDialogue();
        }
    }

    private void endDialogue() {
        eventBus.publish(new DialogueEvent(DialogueEvent.Type.ENDED, activeDialogueId, null));
        activeDialogueId = null;
        currentNode = null;
    }
    
    public boolean isDialogueActive() {
        return activeDialogueId != null;
    }

    public DialogueNode getCurrentNode() {
        return currentNode;
    }
}
