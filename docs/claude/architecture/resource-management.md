# Resource Management Architecture

## Purpose

This document describes the asset and resource management architecture used by JGDX-Shooter-Engine.

The engine uses a centralized resource management approach.

Main principle:

```

Game systems request resources.

Resource manager owns loading and lifetime.

```

Do not load textures, sounds or shaders directly inside gameplay classes.

---

# Asset Directory Structure

Main asset location:

```

assets/

```

Current organization:

```

assets/

├── audio
├── data
├── entities
├── shaders
├── ui
└── world

```

---

# Resource Package

Main Java location:

```

src/main/java/pl/shooter/engine/assets/

```

This package is responsible for:

- locating resources,
- loading assets,
- caching resources,
- releasing resources.

---

# Resource Loading Flow

Runtime flow:

```

Game Object

```

|

v

```

Resource Request

```

|

v

```

Asset Manager

```

|

v

```

Loaded Resource

```

|

v

```

System Rendering / Audio

```

---

# Asset Categories

## Textures

Location:

```

assets/data/textures/

```

Contains:

- entities,
- weapons,
- environment,
- particles.

Examples:

```

assets/data/textures/entities/player

assets/data/textures/weapons/railgun

```

---

## Audio

Location:

```

assets/audio/

```

Structure:

```

audio/

├── ambience
├── entities
├── music
└── sfx

```

Audio resources include:

- music,
- weapon sounds,
- entity sounds,
- ambience.

---

## Entity Prefabs

Location:

```

assets/entities/prefabs/

```

Examples:

```

PLAYER_soldier

WEAPON_railgun_std

PROJECTILE_bullet_std

```

Prefabs define object composition.

They should reference resources instead of loading them.

---

## UI Assets

Location:

```

assets/ui/

```

Examples:

```

icons/

crosshairs/

```

Used by HUD and UI systems.

---

## Shaders

Location:

```

assets/shaders/

````

Shaders should be managed centrally.

Avoid:

```java
new ShaderProgram(...)
````

inside rendering objects.

---

# Asset Manager Responsibilities

The resource manager should handle:

- loading,
- caching,
- lookup,
- disposal.

Example:

```
Request texture

        |

        v

Check cache

        |

        +---- exists

        |

        v

Return existing instance
```

---

# Resource Lifetime

Resources have three states:

```
UNLOADED

    |

    v

LOADED

    |

    v

DISPOSED
```

The system must prevent:

- duplicate loading,
- memory leaks,
- premature disposal.

---

# Texture Management

Textures should be loaded once.

Bad:

```java
Texture texture = new Texture(path);
```

inside:

- entity classes,
- components,
- systems.

Better:

```
ResourceManager

        |

        v

Texture instance
```

---

# Audio Management

Audio should follow the same pattern.

Bad:

```java
new Sound(file);
```

during gameplay.

Better:

```
AudioManager

        |

        v

Cached sound
```

---

# Configuration Resources

Configuration files:

```
assets/data/configs/
```

Examples:

```
engine.toml

hud-layout.json
```

Configuration loading should be separated from rendering resources.

---

# Resource And ECS

Components store references or identifiers.

They should not own resources.

Bad:

```java
class TextureComponent {

    Texture texture;

}
```

Better:

```java
class TextureComponent {

    String textureId;

}
```

The renderer resolves the resource.

---

# Resource And Prefabs

Prefabs should reference resources by ID.

Example:

```json
{
    "texture": "entities/player/soldier"
}
```

not:

```json
{
    "textureObject": {}
}
```

---

# Resource Loading During Startup

Large resources should preferably be loaded:

- during initialization,
- loading screens,
- map transitions.

Avoid loading heavy assets during combat.

---

# Resource Disposal

On shutdown:

```
Game

    |

    v

Resource Manager

    |

    v

Dispose resources
```

Dispose:

- textures,
- sounds,
- music,
- shaders.

---

# Debugging Resources

When resource loading fails check:

1. Path.

2. Filename case.

3. Resource registration.

4. Cache state.

5. Disposal order.

Linux filesystem is case-sensitive.

Example:

Wrong:

```
Player.png
```

when code requests:

```
player.png
```

---

# Adding New Resource

Workflow:

## Step 1

Place asset in correct directory.

Example:

```
assets/data/textures/entities/new_enemy/
```

---

## Step 2

Add configuration reference.

---

## Step 3

Load through resource system.

---

## Step 4

Test loading and disposal.

---

# Common Mistakes

## Loading In Entity

Bad:

```java
class Zombie {

    texture = new Texture(...);

}
```

---

## Duplicate Loading

Bad:

```
100 enemies

100 texture instances
```

Better:

```
100 entities

1 cached texture
```

---

## Hardcoded Paths

Bad:

```java
load("assets/data/textures/a.png");
```

everywhere.

Better:

```
resource identifier
```

---

## Resource Ownership Confusion

Bad:

```
System creates texture

Entity destroys texture
```

Ownership should belong to resource manager.

---

# Rules For Claude

When modifying resources:

DO:

- use centralized resource management,
- keep assets separated by category,
- reference resources by IDs,
- cache loaded resources,
- dispose resources correctly.

DO NOT:

- load textures in entities,
- load sounds in gameplay systems,
- create duplicate resources,
- hardcode asset paths everywhere,
- store LibGDX resource objects in components.
