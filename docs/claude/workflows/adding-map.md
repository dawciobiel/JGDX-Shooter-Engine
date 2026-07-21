# Adding A Map Workflow

## Purpose

Maps in JGDX-Shooter-Engine are data-driven world definitions.

A map contains:

- terrain,
- entities,
- navigation data,
- triggers,
- scripts,
- audio,
- visual resources.

Main location:

```

assets/world/maps/

```

---

# Map Structure

A typical map:

```

assets/world/maps/map_name/

```

contains:

```

audio/

backgrounds/

data/

nav/

scripts/

tilesets/

```

Example:

```

assets/world/maps/flamethrower_test/

```

---

# Before Creating A New Map

Check existing maps first:

```

assets/world/maps/

```

Look for:

- similar gameplay,
- existing triggers,
- existing navigation setup,
- reusable assets.

Do not duplicate existing maps without reason.

---

# Map Creation Workflow

The expected flow:

```

Create map directory

```
    |

    v
```

Add world data

```
    |

    v
```

Add tilesets/resources

```
    |

    v
```

Configure entities

```
    |

    v
```

Add navigation

```
    |

    v
```

Test runtime loading

```

---

# Naming Convention

Use descriptive names:

Examples:

```

flamethrower_test

dialogue_test

spawning_test

map_rotation_to_Mars

```

Avoid:

```

map1

test2

new_map

```

unless it is temporary.

---

# Map Data

Map-specific configuration belongs inside:

```

assets/world/maps/<map_name>/data/

```

Keep map data separate from global configuration.

Global configuration:

```

assets/data/configs/

```

Map configuration:

```

assets/world/maps/<map_name>/data/

```

---

# Entity Placement

Entities should be created through the existing ECS pipeline.

Preferred:

```

map definition

```
    |

    v
```

EntityFactory

```
    |

    v
```

Entity with components

````

Do not manually instantiate entities in map code.

Avoid:

```java
new Entity()
````

inside map loading logic.

---

# Navigation

Navigation data belongs in:

```
assets/world/maps/<map_name>/nav/
```

Related systems:

```
PathfindingSystem

SteeringSystem
```

When adding AI navigation:

verify:

* navigation data exists,
* walkable areas are correct,
* pathfinding works.

---

# Triggers

Map events should use existing trigger architecture.

Related:

```
TriggerComponent

TriggerSystem

TriggerEvent
```

Examples:

* doors,
* messages,
* music changes,
* level transitions.

Avoid direct calls between map objects.

Preferred:

```
Trigger

        |

        v

EventBus

        |

        v

System reaction
```

---

# Map Audio

Map-specific audio:

```
assets/world/maps/<map_name>/audio/
```

Global audio:

```
assets/audio/
```

Use map audio for:

* ambience,
* footsteps,
* local effects.

---

# Testing A New Map

Verify:

## Loading

* map loads correctly,
* assets exist,
* no missing resources.

## Gameplay

* player spawns,
* entities appear,
* triggers work.

## Navigation

* AI can move,
* obstacles work,
* pathfinding succeeds.

## Completion

Check:

```
MapCompletionSystem
```

---

# Debugging Map Problems

Check:

```
MapSystem

EntityFactory

TriggerSystem

PathfindingSystem

assets/world/maps/<map_name>
```

Common problems:

* incorrect directory structure,
* missing tileset,
* invalid entity definition,
* missing navigation data,
* broken asset path.

---

# Rules For Claude

When creating maps:

DO:

* follow existing map structure,
* reuse assets,
* use ECS entity creation,
* configure through data files,
* add navigation when needed.

DO NOT:

* hardcode entities in Java,
* duplicate global assets,
* bypass EntityFactory,
* create custom map loading logic,
* store gameplay logic inside map files.
