# Adding New Map Workflow

## Purpose

This document describes the standard process for creating a new map in JGDX-Shooter-Engine.

Maps are data-driven game content.

A map consists of:

- TMJ map definition,
- tilesets,
- entities,
- prefabs,
- triggers,
- navigation data,
- audio,
- gameplay configuration.

---

# Map Creation Flow

General workflow:

```

Gameplay idea

```

    |

    v

```

Create map structure

```

    |

    v

```

Prepare tilesets

```

    |

    v

```

Design terrain

```

    |

    v

```

Place entities

```

    |

    v

```

Configure gameplay objects

```

    |

    v

```

Add scripts / triggers

```

    |

    v

```

Test with engine

```

---

# Map Location

Maps are stored in:

```

assets/world/maps/

```

Existing examples:

```

audio_tester

dialogue_test

dodger_test

flamethrower_test

lightning_test

rocket_test

sniper_test

spawning_test

```

---

# Step 1 - Create Map Directory

Recommended structure:

```

assets/world/maps/map_name/

```

Example:

```

assets/world/maps/new_level/

```

Possible contents:

```

audio/

backgrounds/

data/

nav/

scripts/

tilesets/

```

Follow existing maps.

---

# Step 2 - Create TMJ Map

Maps are created using Tiled.

The map should define:

- layers,
- collision information,
- objects,
- triggers,
- spawn points.

Keep gameplay data separate from rendering data.

---

# Step 3 - Tilesets

Location:

```

assets/world/tilesets/

```

or:

```

assets/world/maps/<map>/tilesets/

```

Before creating a new tileset:

check existing assets.

Avoid duplicating identical tiles.

---

# Step 4 - Entity Placement

Entities should be created through prefabs.

Prefab location:

```

assets/entities/prefabs/

```

Examples:

```

ENEMY_zombie_runner

WEAPON_railgun_std

PICKUP_energy_std

INTERACTABLE_door_std

```

Do not manually create entities inside map loading code.

---

# Step 5 - Map Objects

Common map objects:

## Enemies

Example:

```

ENEMY_zombie_runner

```

Processed by:

```

SpawningSystem

AISystem

```

---

## Pickups

Examples:

```

PICKUP_9mm_std

PICKUP_energy_std

PICKUP_napalm_std

```

Processed by:

```

ItemPickupSystem

```

---

## Interactables

Examples:

```

INTERACTABLE_door_std

INTERACTABLE_switch_std

```

Processed by:

```

InteractionSystem

```

---

## Triggers

Examples:

```

TRIGGER_exit_zone_to_mars

TRIGGER_message_std

TRIGGER_music_on

```

Processed by:

```

TriggerSystem

```

---

# Step 6 - Navigation Data

Maps requiring AI navigation need:

```

nav/

```

Navigation is used by:

```

PathfindingSystem

SteeringSystem

```

Validate:

- reachable areas,
- obstacles,
- enemy movement.

---

# Step 7 - Audio

Map-specific audio belongs in:

```

assets/world/maps/<map>/audio/

```

Examples:

```

ambience/

sfx/

```

Global sounds belong in:

```

assets/audio/

```

---

# Step 8 - Scripts

Map-specific scripts:

```

assets/world/maps/<map>/scripts/

```

Use scripts for:

- events,
- sequences,
- objectives.

Do not put general engine logic here.

---

# Step 9 - Map Completion

If the map has completion conditions:

Update:

```

MapCompletionSystem

```

Related documentation:

```

docs/system-map-completion.md

```

Possible conditions:

```

Reach extraction zone

Kill all enemies

Complete objective

Trigger event

```

---

# Step 10 - Testing

Before adding a map to normal rotation:

Create a test phase.

Verify:

## Loading

- map loads correctly,
- assets are found,
- no missing references.

## Gameplay

- entities spawn,
- collisions work,
- triggers activate.

## AI

- navigation works,
- enemies reach player,
- obstacles are respected.

## Performance

Check:

- entity count,
- particles,
- audio,
- rendering.

---

# Example Map Creation

Example:

Create:

```

assets/world/maps/alien_base/

```

Structure:

```

alien_base/

├── data/
├── nav/
├── scripts/
├── tilesets/
└── alien_base.tmj

```

Add:

```

PLAYER_soldier

ENEMY_zombie_runner

WEAPON_glock_17

TRIGGER_exit_zone_to_mars

```

Test:

```

MapSystem

SpawningSystem

AISystem

CollisionSystem

````

---

# Common Mistakes

## Creating Map Logic In Java

Avoid:

```java
if(mapName.equals("level1"))
````

Prefer:

```
TMJ data

+

configuration
```

---

## Duplicating Prefabs

Avoid:

```
assets/world/maps/map1/custom_enemy.json
```

when:

```
assets/entities/prefabs/
```

already contains the entity.

---

## Missing Navigation

If enemies cannot move:

Check:

```
nav/
```

before changing AI code.

---

## Hardcoded Coordinates

Avoid:

```java
spawn(120,350);
```

Prefer:

```
map object position
```

---

# Rules For Claude

When creating a map:

DO:

- follow assets/world/maps structure,
- use existing prefabs,
- use Tiled data,
- add navigation when required,
- test with engine systems.

DO NOT:

- hardcode map behaviour,
- duplicate entity definitions,
- bypass EntityFactory,
- put gameplay logic in map loader,
- create unnecessary Java classes for map content.
