# Asset Pipeline Architecture

## Purpose

This document describes the asset organization and loading principles used by JGDX-Shooter-Engine.

The engine uses a structured, data-driven asset pipeline.

Assets are separated by purpose:

```

Raw assets

```

|

v

```

Processed assets

```

|

v

```

Configuration references

```

|

v

```

Runtime loading

```

|

v

```

Engine systems

```

---

# Main Asset Directory

Root:

```

assets/

```

Structure:

```

assets/

├── audio/
├── data/
├── dev/
├── entities/
├── lang/
├── shaders/
├── ui/
└── world/

```

---

# Audio Assets

Location:

```

assets/audio/

```

Structure:

```

audio/

├── ambience/
├── entities/
├── music/
└── sfx/

```

---

## Entity Audio

Location:

```

assets/audio/entities/

```

Examples:

```

entities/

├── enemies/
│   ├── spider/
│   └── zombie/
│
├── player/
│
└── weapons/
├── flamethrower/
├── lightning_gun/
└── railgun_std/

```

Used for:

- entity sounds,
- weapon sounds,
- enemy sounds.

---

## Global Audio

Location:

```

assets/audio/sfx/global/

```

Examples:

```

taunt/

weapons/

default/

```

Used for sounds shared by many systems.

---

# Data Assets

Location:

```

assets/data/

```

Structure:

```

data/

├── configs/
├── dialogues/
├── fonts/
├── materials/
├── particles/
├── prefabs/
└── textures/

```

---

# Configuration Files

Location:

```

assets/data/configs/

```

Contains:

- engine configuration,
- gameplay configuration,
- HUD configuration.

Examples:

```

engine.toml

hud-layout.json

```

Configuration should contain values that may change during development.

Avoid hardcoding gameplay values in Java.

---

# Texture Pipeline

Location:

```

assets/data/textures/

```

Structure:

```

textures/

├── entities/
├── environment/
├── particles/
└── weapons/

```

---

# Entity Textures

Location:

```

assets/data/textures/entities/

```

Examples:

```

entities/

├── enemies/
│   ├── spider/
│   └── zombie/
│
├── player/
│
├── pickups/
│
└── projectiles/

```

---

# Raw Texture Files

Many assets use:

```

raw/

```

directories.

Example:

```

player/

└── raw/

```

└── raw_walk_E/

```

```

Purpose:

- source images,
- animation frames,
- atlas generation input.

Processed assets should be separated from source files.

---

# Weapon Textures

Location:

```

assets/data/textures/weapons/

```

Examples:

```

pistol/

shotgun/

railgun/

rocket_launcher/

flamethrower/

```

---

# Particle Assets

Location:

```

assets/data/particles/

```

Used by:

- explosions,
- flames,
- projectiles,
- visual effects.

Related component:

```

ParticleComponent

```

---

# Entity Prefabs

Location:

```

assets/entities/prefabs/

```

Prefabs define runtime entity composition.

Naming convention:

```

CATEGORY_name

```

Examples:

```

ENEMY_zombie_runner

WEAPON_glock_17

PROJECTILE_rocket_std

PICKUP_energy_std

INTERACTABLE_door_std

```

---

# Prefab Architecture

Flow:

```

Prefab

```

|

v

```

EntityTemplate

```

|

v

```

EntityFactory

```

|

v

```

Entity

```

|

v

```

Systems process components

```

Do not manually create entities in gameplay code.

---

# World Assets

Location:

```

assets/world/

```

Structure:

```

world/

├── maps/
└── tilesets/

```

---

# Maps

Location:

```

assets/world/maps/

```

Each map may contain:

```

map_name/

├── audio/
├── backgrounds/
├── data/
├── nav/
├── scripts/
└── tilesets/

```

Maps should reference existing prefabs.

---

# UI Assets

Location:

```

assets/ui/

```

Structure:

```

ui/

├── crosshairs/
└── icons/

```

Used by:

```

HUD system

```

---

# Shaders

Location:

```

assets/shaders/

```

Shaders should be:

- reusable,
- configurable,
- independent from gameplay logic.

---

# Localization

Location:

```

assets/lang/

```

Used for:

- messages,
- dialogues,
- UI text.

---

# Asset Loading Rules

Claude should follow these rules:

## Prefer Existing Assets

Before creating:

```

new_texture.png

```

check:

```

assets/

```

for reusable resources.

---

## Keep Correct Ownership

Examples:

Weapon sound:

```

assets/audio/entities/weapons/

```

not:

```

assets/world/maps/

```

Global UI icon:

```

assets/ui/icons/

```

not:

```

assets/data/textures/entities/

```

---

## Do Not Duplicate Files

Avoid:

```

weapon1/icon.png
weapon2/icon.png

```

when one shared icon is sufficient.

---

# Asset Naming Rules

Use descriptive names.

Examples:

Good:

```

PROJECTILE_rocket_std
WEAPON_railgun_std
ENEMY_zombie_runner

```

Bad:

```

test1.png

new_weapon.png

image002.png

````

---

# Runtime Loading Principles

Runtime code should:

- load through existing loaders,
- use configuration references,
- avoid hardcoded paths.

Avoid:

```java
load("assets/myfile.png");
````

Prefer:

```
configuration

        |

        v

asset loader

        |

        v

runtime object
```

---

# Rules For Claude

When adding assets:

DO:

- follow existing directory structure,
- reuse existing resources,
- use prefabs,
- update schemas if needed,
- keep assets data-driven.

DO NOT:

- hardcode asset paths,
- duplicate resources,
- mix map assets with global assets,
- put gameplay logic into assets,
- create random directories.
