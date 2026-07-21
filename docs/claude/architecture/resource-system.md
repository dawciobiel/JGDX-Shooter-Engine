# Resource System Architecture

## Purpose

This document describes the resource and asset architecture used by JGDX-Shooter-Engine.

The engine uses external assets separated from Java code.

Main principle:

```

Code references resources.

Resources define visual, audio and configuration data.

```

Avoid embedding game assets directly in Java code.

---

# Asset Directory Structure

Main location:

```

assets/

```

Structure:

```

assets/

├── audio
├── data
├── dev
├── entities
├── lang
├── shaders
├── ui
└── world

```

Each directory has a specific responsibility.

---

# Audio Assets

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

---

# Audio Categories

## Ambience

Location:

```

assets/audio/ambience/

```

Contains:

- global ambient sounds,
- environmental sounds.

---

## Entity Audio

Location:

```

assets/audio/entities/

```

Contains sounds belonging to entities.

Examples:

```

enemies/

player/

weapons/

```

---

## Music

Location:

```

assets/audio/music/

```

Contains:

- background music,
- level music.

---

## SFX

Location:

```

assets/audio/sfx/

```

Contains:

- UI sounds,
- global effects,
- generic effects.

---

# Data Assets

Location:

```

assets/data/

```

Contains engine data.

Structure:

```

data/

├── configs
├── dialogues
├── fonts
├── materials
├── particles
├── prefabs
└── textures

```

---

# Configuration Assets

Location:

```

assets/data/configs/

```

Contains:

- engine configuration,
- gameplay configuration,
- HUD configuration.

Configuration should be documented and validated.

---

# Texture Assets

Location:

```

assets/data/textures/

```

Structure:

```

textures/

├── entities
├── environment
├── particles
└── weapons

```

---

# Entity Textures

Location:

```

assets/data/textures/entities/

```

Contains textures for:

- players,
- enemies,
- pickups,
- projectiles.

---

# Weapon Textures

Location:

```

assets/data/textures/weapons/

```

Contains:

- weapon graphics,
- icons,
- sprites.

---

# Entity Prefabs

Location:

```

assets/entities/prefabs/

```

Prefabs define reusable ECS entities.

Examples:

```

PLAYER_soldier

ENEMY_zombie_runner

WEAPON_railgun_std

PROJECTILE_rocket_std

```

---

# Prefab Rules

Prefabs should contain:

- component definitions,
- initial values,
- asset references.

Prefabs should NOT contain:

- Java code,
- gameplay algorithms,
- system logic.

---

# UI Assets

Location:

```

assets/ui/

```

Contains:

- HUD icons,
- crosshairs,
- UI graphics.

Examples:

```

assets/ui/icons/

assets/ui/crosshairs/

```

UI assets should not be mixed with gameplay textures.

---

# World Assets

Location:

```

assets/world/

```

Contains:

- maps,
- tilesets,
- world-specific resources.

Structure:

```

world/

├── maps
└── tilesets

```

---

# Map Resources

Location:

```

assets/world/maps/<map_name>/

```

Possible directories:

```

audio/

backgrounds/

data/

nav/

scripts/

tilesets/

```

Map-specific resources should stay inside the map directory.

---

# Shaders

Location:

```

assets/shaders/

```

Contains GPU shader programs.

Shaders should be reusable.

Avoid creating duplicate shaders for small variations.

---

# Resource Loading Rules

When loading resources:

Prefer:

```

central resource management

```

over:

```

loading files directly everywhere

```

---

# Resource Naming

Use descriptive names.

Good:

```

zombie_runner_idle.png

railgun_projectile.png

weapon_reload.wav

```

Avoid:

```

image1.png

test2.png

new.png

```

---

# Adding New Asset

Workflow:

## Step 1

Choose correct category.

Example:

New enemy texture:

```

assets/data/textures/entities/enemies/

```

---

## Step 2

Create or update configuration.

Example:

Prefab reference:

```

ENEMY_new_enemy

```

---

## Step 3

Update documentation if needed.

---

## Step 4

Test loading.

Verify:

- correct path,
- correct format,
- no duplicates.

---

# Asset Ownership Rules

Global resource:

```

assets/audio/
assets/data/
assets/ui/

```

Map-specific resource:

```

assets/world/maps/<map>/

```

Entity-specific resource:

```

assets/entities/
assets/data/textures/entities/

```

---

# Resource And ECS

Entities reference assets through components.

Example:

```

Entity

*

TextureComponent

*

asset path

```

The entity does not contain the texture data itself.

---

# Resource And Configuration

Configuration should reference assets.

Example:

Good:

```

weapon.json

texture = "weapons/railgun"

```

Bad:

```

Java code

loads:

"/home/user/project/assets/..."

```

---

# Resource Optimization

Avoid:

- loading the same resource multiple times,
- unused assets,
- duplicated files.

Prefer:

- caching,
- shared resources,
- centralized loading.

---

# Development Assets

Location:

```

assets/dev/

```

Development-only resources belong here.

Do not use them in production content.

---

# Common Mistakes

## Wrong Asset Location

Bad:

```

assets/data/textures/entities/

```

for a map-only background.

Better:

```

assets/world/maps/map/backgrounds/

````

---

## Hardcoded Paths

Bad:

```java
new Texture(
"/home/user/assets/player.png"
);
````

Better:

```
asset reference
```

---

## Duplicate Resources

Avoid:

```
enemy.png

enemy_new.png

enemy_final.png
```

---

## Mixing Configuration And Assets

Configuration files define references.

They do not replace asset directories.

---

# Rules For Claude

When modifying resources:

DO:

* use existing directory structure,
* keep assets external,
* update references,
* avoid duplicates,
* document new resource types.

DO NOT:

* hardcode absolute paths,
* place files randomly,
* duplicate existing assets,
* mix map and global resources,
* embed assets into Java code.
