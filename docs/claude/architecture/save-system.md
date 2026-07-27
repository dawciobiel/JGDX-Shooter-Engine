# Save System Architecture

## Purpose

This document describes the save/load architecture used by JGDX-Shooter-Engine.

The save system stores persistent game state while preserving ECS architecture.

Main principle:

```

Save files contain game state data.

They do not contain runtime objects.

```

Do not serialize engine objects directly.

---

# Save Package Structure

Main location:

```

src/main/java/pl/shooter/engine/save/

```

The save system is responsible for:

- creating save data,
- writing files,
- loading game state,
- restoring persistent entities.

---

# Save Architecture Overview

Runtime flow:

```

Game State

```

|

v

```

Save System

```

|

v

```

Serialized Data

```

|

v

```

Save File

```

Loading:

```

Save File

```

|

v

```

Save System

```

|

v

```

EntityFactory

```

|

v

```

Restored ECS world

````

---

# ECS And Saving

The ECS world contains two types of data:

## Persistent Data

Should be saved:

Examples:

- player position,
- player statistics,
- inventory,
- collected items,
- completed objectives,
- world progression.

---

## Runtime Data

Should not normally be saved:

Examples:

- rendering state,
- temporary particles,
- active sounds,
- cached paths,
- AI internal execution state.

---

# Entity Saving

Entities should not be serialized directly.

Bad:

```java
serialize(Entity entity);
````

Reason:

Entity contains runtime references.

---

Better:

```
Entity

    |

    v

Save DTO

    |

    v

JSON/TOML
```

---

# Save Data Model

Save data should contain only required state.

Example:

```
SaveGame

├── metadata
├── player
├── world
├── entities
└── progress
```

---

# Player Data

Player save should contain:

Examples:

```
position

health

inventory

weapons

statistics
```

Related components:

```
PlayerComponent

HealthComponent

InventoryComponent

PlayerStatsComponent

WeaponComponent
```

---

# World Data

World save may contain:

Examples:

- current map,
- opened doors,
- destroyed objects,
- activated switches,
- completed areas.

Related systems:

```
MapSystem

TriggerSystem

MapCompletionSystem
```

---

# Entity Restoration

Loading should use existing ECS creation mechanisms.

Preferred flow:

```
Save Data

    |

    v

EntityFactory

    |

    v

EntityManager

    |

    v

Components restored
```

Do not manually create entities with:

```java
new Entity();
```

outside ECS management.

---

# Configuration And Save Files

Configuration:

```
assets/
```

Save data:

```
user data directory
```

should be separate.

Do not modify assets during gameplay.

---

# Serialization Format

The project already uses:

```
Jackson JSON
NightConfig
```

Serialization should remain compatible with existing configuration architecture.

---

# Save Versioning

Save files should contain version information.

Example:

```json
{
    "version": 1
}
```

Purpose:

Allow migration after engine changes.

---

# Save Migration

When changing data structures:

Example:

Before:

```
player.health
```

After:

```
player.stats.health
```

Implement migration instead of breaking old saves.

---

# Auto Save

Auto-save should be triggered by gameplay events.

Examples:

- completing map,
- checkpoint reached,
- mission completed.

Avoid:

```
save every frame
```

---

# Events And Save System

Save system should react to events.

Example:

```
MapCompletedEvent

        |

        v

SaveSystem

        |

        v

Create save
```

Avoid direct calls from unrelated systems.

---

# Loading Flow

Recommended:

```
Load request

    |

    v

Clear current world

    |

    v

Load save data

    |

    v

Create entities

    |

    v

Restore components

    |

    v

Resume game
```

---

# Save Testing

Test:

- saving player state,
- loading player state,
- entity restoration,
- inventory persistence,
- map progress,
- save migration.

---

# Common Mistakes

## Serializing ECS Objects

Bad:

```java
ObjectOutputStream(EntityManager);
```

Problem:

- runtime references,
- invalid state,
- compatibility problems.

---

## Saving Everything

Bad:

```
save all components
```

Some components are temporary.

---

## Save Logic Inside Components

Bad:

```java
HealthComponent.save();
```

Components should store data only.

---

## Direct World Manipulation

Bad:

```java
saveSystem.createEnemy();
```

Use:

```
EntityFactory
```

---

# Rules For Claude

When modifying save/load:

DO:

- use DTO-like save structures,
- save persistent state only,
- use EntityFactory,
- preserve ECS architecture,
- support save versions,
- use events.

DO NOT:

- serialize runtime objects,
- save rendering state,
- save AI execution internals,
- modify assets,
- bypass ECS creation.
