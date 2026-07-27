# World And Map System Architecture

## Purpose

This document describes the world and map architecture used by JGDX-Shooter-Engine.

The world system is data-driven and based on external map resources.

Main principle:

```

Maps describe the world.

Systems interpret and process the world.

```

Do not hardcode level layout or gameplay objects inside Java code.

---

# World Package Structure

Main location:

```

src/main/java/pl/shooter/engine/world/

```

Current structure:

```

world/

└── tmj

```

The world package is responsible for:

- loading maps,
- managing world state,
- integrating tiles,
- providing world data to systems.

---

# World Assets

Main location:

```

assets/world/

```

Structure:

```

world/

├── maps
└── tilesets

```

---

# Map Structure

Maps are stored in:

```

assets/world/maps/

```

Example:

```

maps/

├── template
├── audio_tester
├── flamethrower_test
├── sniper_test
└── spawning_test

```

Each map can contain:

```

map/

├── data
├── tilesets
├── backgrounds
├── audio
├── nav
└── scripts

```

---

# Map Data

Maps contain data describing:

- terrain,
- entities,
- triggers,
- navigation,
- environmental settings.

The map file should describe state.

Gameplay behaviour belongs to systems.

---

# TMJ Integration

The engine uses TMJ/Tiled map format.

Related package:

```

engine/world/tmj/

```

Responsibilities:

- loading Tiled data,
- converting map objects,
- exposing world information.

Avoid placing gameplay logic inside TMJ loaders.

---

# Map Loading Flow

Runtime flow:

```

Map Request

```

|

v

```

Map Loader

```

|

v

```

TMJ Data

```

|

v

```

World Creation

```

|

v

```

EntityFactory

```

|

v

```

ECS World

```

---

# Entity Spawning From Maps

Maps should reference entities.

Example:

```

Map Object

```

    |

    v

```

Prefab ID

```

    |

    v

```

EntityFactory

```

    |

    v

```

ECS Entity

```

Do not create entities manually inside map loading code.

---

# Entity Prefabs And Maps

Entity definitions belong in:

```

assets/entities/prefabs/

```

Example:

```

ENEMY_zombie_runner

WEAPON_railgun_std

PROP_barrel_red

```

Maps reference prefabs.

Maps should not duplicate entity definitions.

---

# World Systems

Important systems:

```

MapSystem

SpawningSystem

TriggerSystem

MapCompletionSystem

```

---

# MapSystem

Responsible for:

- current map state,
- loading/unloading,
- world information.

It should not:

- control enemies,
- manage combat,
- render objects.

---

# SpawningSystem

Responsible for:

- creating entities,
- spawn points,
- waves.

Related assets:

```

assets/entities/prefabs/

```

---

# TriggerSystem

Responsible for:

- map triggers,
- events,
- scripted interactions.

Example:

```

Player enters area

```

    |

    v

```

TriggerEvent

```

    |

    v

```

Game reaction

```

---

# Navigation Data

Navigation resources:

```

assets/world/maps/*/nav/

```

Used by:

```

PathfindingSystem

```

Navigation should be generated or loaded separately from gameplay logic.

---

# Map Completion

Related system:

```

MapCompletionSystem

```

Responsible for:

- objectives,
- completion state,
- progression events.

Example flow:

```

Objectives complete

```

    |

    v

```

MapCompletedEvent

```

    |

    v

```

SaveSystem

```

---

# Map Audio

Maps may contain local audio:

Example:

```

assets/world/maps/flamethrower_test/audio/

```

Used for:

- ambience,
- local effects,
- environment sounds.

Global audio belongs in:

```

assets/audio/

```

---

# Map Scripts

Map scripts should not replace engine systems.

Good:

```

Trigger

```

|

v

```

Event

```

|

v

```

System

```

Bad:

```

Map script

```

|

v

```

Directly modifies every entity

```

---

# World And ECS

The world creates ECS entities.

Example:

```

Map

|

v

EntityFactory

|

v

EntityManager

|

v

Components

```

The world does not own gameplay logic.

---

# Adding New Map

Workflow:

## Step 1

Create map in Tiled.

---

## Step 2

Add required tilesets.

Location:

```

assets/world/tilesets/

````

---

## Step 3

Add entity references.

---

## Step 4

Add navigation data.

---

## Step 5

Test loading.

---

# Adding New Map Object

Workflow:

1. Define prefab.

2. Add schema/configuration if needed.

3. Reference prefab from map.

4. Verify EntityFactory integration.

---

# Performance Rules

Avoid:

- loading all maps permanently,
- creating unused entities,
- rebuilding navigation every frame.

Prefer:

- loading current world only,
- streaming when required,
- cached resources.

---

# Common Mistakes

## Hardcoded Levels

Bad:

```java
spawnEnemy(10,20);
````

Better:

```
Map data

+

Prefab reference
```

---

## Logic Inside Map Loader

Bad:

```java
if(object.type == "door")
{
    openDoor();
}
```

Better:

```
Map object

+

Component

+

System
```

---

## Duplicated Entity Definitions

Bad:

```
Map contains enemy statistics
```

Better:

```
Map references prefab
```

---

## World Owning Gameplay

Bad:

```
WorldManager handles combat
```

Better:

```
World provides data

Systems execute behaviour
```

---

# Rules For Claude

When modifying world/map systems:

DO:

- keep maps data-driven,
- use TMJ loading,
- use EntityFactory,
- use prefabs,
- use ECS systems,
- keep gameplay outside loaders.

DO NOT:

- hardcode map layouts,
- create entities manually,
- put combat logic in maps,
- bypass prefab system,
- mix rendering and world management.
