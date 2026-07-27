# Dialogue and Narrative System

The Dialogue and Narrative System provides a structured way to implement branching dialogues, NPC interactions, and narrative-driven events in the engine.

## Overview

The system consists of:

- **Data Layer**: JSON-based dialogue definitions using a node-based structure.
- **Narrative Service**: Central access point for dialogue and localization (`I18nService`).
- **ECS Integration**: `DialogueComponent` for attaching dialogues to entities, and `DialogueSystem` for processing logic.
- **UI Layer**: `DialogueRenderer` for visual representation, decoupled from `UISystem`.

## Data Structure

Dialogues are defined in `assets/data/dialogues/` using JSON.

### Dialogue Schema

```json
{
  "dialogues": {
    "dialogue_id": {
      "id": "dialogue_id",
      "startNodeId": "start",
      "nodes": {
        "node_id": {
          "id": "node_id",
          "speaker": "Speaker Name",
          "text": "I18N_KEY",
          "type": "CHOICE|INFO|INPUT|CONFIRMATION",
          "options": [
            { "text": "OPTION_I18N_KEY", "nextNodeId": "next_node_id" }
          ],
          "actions": ["action_id"]
        }
      }
    }
  }
}
```

## Setup Instructions

### 1. Create a Dialogue

Add your dialogue file to `assets/data/dialogues/`. Ensure all text fields use I18n keys.

### 2. Localization

Add translations to `assets/lang/pl.json` (or other languages):

```json
{
  "I18N_KEY": "Translated text here"
}
```

### 3. Attach to Entity

Add the `DialogueComponent` to your entity configuration:

```json
"Dialogue": {
  "dialogueId": "your_dialogue_id",
  "autoStart": false,
  "repeat": true,
  "pauseGame": true
}
```

And set the `InteractableComponent` type to `DIALOGUE`.

## Gameplay

During an active dialogue:

- Use **[1-4]** to select options.
- Use **[SPACE]** to advance the dialogue.
- Use **[ESC]** to exit the dialogue prematurely.

## Styling UI

The `DialogueRenderer` uses `DialogueUIStyle` for styling. Future updates will support loading these styles from a configuration file.
