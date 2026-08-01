# JGDX-Shooter-Engine

<!-- Ten plik ma własną, celową konwencję zapisu: sekcje jako nagłówki pierwszego
     poziomu, dużo światła między akapitami oraz bloki kodu bez języka (drzewa
     katalogów, schematy przepływu). Reguły, które to zgłaszają, są tu wyłączone —
     pozostałe (m.in. limit długości linii) obowiązują normalnie. -->
<!-- markdownlint-disable-file MD004 MD012 MD025 MD031 MD040 MD046 -->

## AI Development Context

This document defines how AI assistants should work with the
JGDX-Shooter-Engine repository.

This is not a replacement for project documentation.

The purpose of this file is to:

- provide project orientation,
- define development workflow,
- point to existing documentation,
- prevent architectural mistakes,
- preserve project conventions.

Detailed technical documentation is located in:

docs/

Always consult relevant documentation before making architectural decisions.


---

# Project Identity


## Overview

JGDX-Shooter-Engine is a Java 21 based shooter engine built with libGDX.

The project is designed around:

- Entity Component System architecture,
- data-driven gameplay,
- configurable entities,
- reusable engine subsystems,
- externalized assets,
- JSON schema validated configuration.


The project separates:

Engine code:

    pl.shooter.engine


Game/application code:

    pl.shooter.game


The engine should remain reusable and independent from game-specific logic.


---

# Core Development Principles


## Data-driven architecture

Prefer data-driven solutions over hardcoded gameplay logic.

Before implementing new gameplay behaviour, consider:

1. Can this be represented as configuration?
2. Can this be represented as a prefab?
3. Can an existing ECS system handle this?
4. Can an existing component be reused?


Avoid:

- hardcoded weapon statistics,
- hardcoded enemy parameters,
- duplicated initialization code,
- gameplay rules hidden inside unrelated classes.


---

## Composition over inheritance

Prefer:

- components,
- systems,
- configuration,
- reusable services.


Avoid creating deep inheritance trees for gameplay objects.


Example:

Preferred:

```

Entity
|

* Component
  |
* System

```


Avoid:

```

Enemy
|

* Zombie
  |

  * FastZombie
    |

    * FireFastZombie

```


---

## Reuse existing architecture

Before creating a new class or subsystem:

1. Search existing implementation.
2. Search documentation.
3. Find similar functionality.
4. Extend existing abstractions when possible.


Do not introduce parallel systems.


---

# Technology Stack


## Language

Java:

```

Java 21

```


## Build System

Gradle Kotlin DSL:

```

build.gradle.kts
settings.gradle.kts
gradle.properties

```


## Game Framework

libGDX:

```

com.badlogicgames.gdx

```


Main dependencies:

```

gdx
gdx-ai
gdx-backend-lwjgl3
gdx-freetype

```


Current version:

```

1.14.2

```


## Configuration

Configuration libraries:

```

NightConfig
Jackson

```


Configuration files are validated using JSON Schema.

Schemas:

```

docs/schemas/

```


## Logging

```

SLF4J
Logback

```


Resource:

```

src/main/resources/logback.xml

```


## Testing

Frameworks:

```

JUnit 5
Mockito

```


Tests:

```

src/test/java

```


## Packaging

Distribution:

```

ShadowJar

TAR.GZ package

```


---

# Application Entry Point


Main class:

```

pl.shooter.game.DesktopLauncher

```


Application configuration:

```

build.gradle.kts

```


---

# Repository Structure


Important directories:


```

assets/
Runtime game resources

src/
Java source code

docs/
Technical documentation

scripts/
Development and utility scripts

tools/
Development tools

saves/
Runtime save files

logs/
Runtime logs

build/
Generated build output

```


Generated directories should not be manually modified:

```

build/
bin/
tmp/

```


---

# Source Layout


Production code:

```

src/main/java/pl/shooter

```


Tests:

```

src/test/java/pl/shooter

```


Main package:

```

pl.shooter

```


Structure:

```

pl/shooter

├── debug

├── engine

│   ├── ai

│   ├── assets

│   ├── config

│   ├── context

│   ├── ecs

│   ├── events

│   ├── graphics

│   ├── hud

│   ├── input

│   ├── logging

│   ├── narrative

│   ├── save

│   ├── state

│   ├── util

│   ├── utils

│   └── world

└── game

```
└── states
```

```


---

# Claude Development Workflow


Before modifying code, follow this process.


## Step 1 — Understand the task

Identify:

- affected subsystem,
- expected behaviour,
- existing similar features.


Do not start implementation immediately.


---

## Step 2 — Locate subsystem


Find relevant package:

Examples:

```

HUD

↓

pl.shooter.engine.hud

AI

↓

pl.shooter.engine.ai

World

↓

pl.shooter.engine.world

Configuration

↓

pl.shooter.engine.config

```


---

## Step 3 — Read documentation


Before architectural changes:

Check:

```

docs/

```


Use the Documentation Index in this file.


---

## Step 4 — Inspect existing implementation


Search for:

- similar classes,
- similar components,
- similar systems,
- existing prefabs,
- existing configuration.


Prefer extending existing solutions.


---

## Step 5 — Check related resources


Depending on the feature:


Gameplay object:

```

assets/entities
docs/game-objects
docs/schemas

```


Weapon:

```

assets/entities/prefabs/WEAPON_*
assets/data/textures/weapons
assets/audio/entities/weapons

```


Enemy:

```

assets/entities/prefabs/ENEMY_*
assets/data/textures/entities/enemies

```


Map:

```

assets/world/maps

````


---

## Step 6 — Implement minimal change


Rules:

- modify only necessary files,
- preserve architecture,
- avoid unrelated refactoring,
- follow existing style.


---

## Step 7 — Verify


Before finishing:

Check:

- compilation,
- tests,
- configuration validity,
- resource loading,
- runtime behaviour.


---

## Step 8 — Commit


Use project Git rules.

```bash
git commit -m "Title" -m "Body line 1." -m "Body line 2."
````

Never use unsafe shell multiline commit messages.

# Documentation Index


The project contains extensive technical documentation.

Before implementing changes, always check the relevant documentation first.


Documentation root:

```

docs/

```


---

# General Architecture


For overall project architecture read:

```

docs/ARCHITECTURE.md

```

For project context:

```

docs/AI_CONTEXT.md

```


These files provide:

- architectural overview,
- design decisions,
- terminology,
- project assumptions.


---

# Documentation Lookup Table


## Architecture

When changing engine architecture:

Read:

```

docs/ARCHITECTURE.md

```

Then inspect:

```

src/main/java/pl/shooter/engine

```


---

# Entity Component System (ECS)


When modifying:

```

engine.ecs

```

Read:

```

docs/documentation-ecs.md

```


Relevant source:

```

src/main/java/pl/shooter/engine/ecs

```


Rules:

- Components contain data.
- Systems contain behaviour.
- Avoid putting gameplay logic inside components.
- Avoid bypassing ECS with direct object references.


---

# Artificial Intelligence


When modifying AI:


Read:

```

docs/behavior-trees.md
docs/propozycja-rozwoju-ai.md
docs/tuning-nawigacji-ai.md

```


Source:

```

src/main/java/pl/shooter/engine/ai

```


Structure:

```

engine/ai

├── btree

│   ├── actions

│   └── conditions

└── pathfinding

```


AI changes should consider:

- behavior trees,
- navigation,
- pathfinding,
- entity components,
- existing AI systems.


---

# Weapons System


When modifying weapons:


Read:

```

docs/system-broni.md
docs/architektura-bron-amunicja-pocisk.md

```


Schemas:

```

docs/schemas/weapon.schema.json
docs/schemas/ammo.schema.json
docs/schemas/projectile.schema.json

```

These per-role schemas only fix the expected `type` and then `$ref` the one
component contract in `entity.schema.json` under `definitions/components`.
They must never list components themselves — each of them used to keep a partial
copy and every copy had drifted. `EntityAssetSchemaTest` enforces this.


Related assets:


Weapons:

```

assets/data/textures/weapons
assets/audio/entities/weapons
assets/entities/prefabs/WEAPON_*

```


Projectiles:

```

assets/entities/prefabs/PROJECTILE_*
assets/data/textures/entities/projectiles

```


Implementation should usually involve:

```

Configuration

↓

Schema

↓

Prefab

↓

Components

↓

Systems

↓

Assets

```


Do not implement weapon statistics directly inside Java classes.


---

# Game Objects


When creating or modifying:

- enemies,
- weapons,
- pickups,
- props,
- triggers,
- NPCs,


Read:

```

docs/game-objects/game-objects-creation.md

```


Schemas:

```

docs/schemas/

```


Prefab location:

```

assets/entities/prefabs

```


Naming convention:


```

ENEMY_

PLAYER_

WEAPON_

PROJECTILE_

PICKUP_

PROP_

TRIGGER_

INTERACTABLE_

NPC_

```


Examples:

```

ENEMY_zombie_runner

WEAPON_railgun_std

PROJECTILE_rocket_std

PICKUP_energy_std

TRIGGER_message_std

```


Always follow existing naming.


---

# Prefab System


When working with prefabs:


Read:

```

docs/architektura-zasobow-i-konfiguracji-prefaby.md

```


Prefab directory:

```

assets/entities/prefabs

```


General flow:


```

Schema

↓

Configuration

↓

Prefab

↓

Entity

↓

Components

↓

Systems

```


Do not create hardcoded entity initialization when a prefab solution is appropriate.


---

# Configuration System


When modifying configuration:


Read:

```

docs/architektura-zasobow-i-konfiguracji.md

```


Schemas:

```

docs/schemas

```


Available schemas:


```

ammo.schema.json

audio.schema.json

character.schema.json

config_wrapper.schema.json

dialogue.schema.json

engine_config.schema.json

entity.schema.json

entity_template.schema.json

gameplay_config.schema.json

hud-layout.schema.json

i18n.schema.json

input.schema.json

map.schema.json

map_completion.schema.json

physics.schema.json

projectile.schema.json

rendering.schema.json

session.schema.json

weapon.schema.json

```


Rules:

- Update schema when adding configuration properties.
- Do not invent undocumented fields.
- Keep loading logic separated from gameplay logic.


---

# HUD System


When modifying HUD:


Read:

```

docs/hud-layout-guide.md

```


Source:

```

src/main/java/pl/shooter/engine/hud

```


Assets:

```

assets/ui

```


HUD changes should consider:

- layout,
- configuration,
- rendering,
- input interaction.


Do not hardcode UI layout values if they belong in configuration.


---

# Dialogue and Narrative System


When modifying dialogues:


Read:

```

docs/dialogue-system.md

```


Related source:

```

engine/narrative

```


Configuration:

```

docs/schemas/dialogue.schema.json

```


---

# World and Maps


When modifying maps:


Read:

```

docs/architektura-map.md
docs/system-map-completion.md
docs/system-cyklu-dnia-i-nocy.md
docs/system-pogody.md

```


World source:

```

engine/world

```


Assets:

```

assets/world

```


Map structure:

```

assets/world/maps/<map_name>

├── audio

├── backgrounds

├── data

├── nav

├── scripts

└── tilesets

```


Maps should be self-contained.


Avoid putting map-specific data into global assets.


---

# Spawning System


When modifying spawning:


Read:

```

docs/system-spawnowania.md

```


Check:

```

assets/entities/prefabs
engine/ecs
engine/world

```


---

# Collision System


When modifying collisions:


Read:

```

docs/architektura-kolizji.md

```


Check:

```

engine/world
engine/ecs/systems

```


---

# Character and Player Systems


When modifying characters:


Read:

```

docs/architektura-postaci.md
docs/statystyki-gracza.md

```


Check:

```

assets/entities/prefabs/PLAYER_*
engine/ecs/components

```


---

# Testing


Before changing behaviour:


Read:

```

docs/testing-guide.md

```


Tests location:

```

src/test/java/pl/shooter

```


Tests should mirror production packages.


Example:

```

src/main/java/pl/shooter/engine/ecs

src/test/java/pl/shooter/engine/ecs

```


---

# Documentation Rules


When introducing a significant architectural change:


Update appropriate documentation.

Possible locations:

```

docs/
docs/schemas/
docs/tasks/

```


Do not create undocumented architecture.


## Markdown Formatting

Documentation must pass `markdownlint`.

Rules:

```

.markdownlint-cli2.yaml          # pliki .md poza docs/
docs/.markdownlint-cli2.yaml     # dokumentacja w docs/

```

Checked in CI:

```

.github/workflows/docs-lint.yml

```

Run locally before committing documentation:

```bash
npx markdownlint-cli2 "*.md" "docs/**/*.md" "assets/**/*.md" "tools/**/*.md"
```

Key conventions:

- maximum line length 180 characters (tables and code blocks exempt),
- every fenced code block declares a language,
- one top-level heading per file.

Exceptions are declared in the configuration files or inline in a given file,
always with a comment explaining why.

# Technical Development Rules


This section defines implementation rules for the engine.

Follow existing architecture before introducing new solutions.


---

# ECS Rules


JGDX-Shooter-Engine uses Entity Component System architecture.


Core rule:

```

Components = Data

Systems = Behaviour

Entities = Composition

```


## Components


Components should:

- contain state,
- contain configuration data,
- be lightweight,
- avoid complex behaviour.


Avoid:

- business logic,
- rendering logic,
- AI decisions,
- direct system calls.


Example:


Good:

```

HealthComponent

* currentHealth
* maxHealth

```


Bad:

```

HealthComponent

* takeDamage()
* spawnEffects()
* updateUI()

```


---

## Systems


Systems should:

- process entities,
- contain gameplay logic,
- operate on components,
- be reusable.


Avoid:

- storing unnecessary entity state,
- creating dependencies between unrelated systems.


---

# Entity Rules


Entities should be created through existing mechanisms.

Prefer:


```

Configuration

↓

Prefab

↓

Entity Factory

↓

Components

↓

Systems

```


Avoid:

```

new Enemy()

new Weapon()

new Projectile()

```


inside gameplay code unless an existing pattern requires it.


---

# libGDX Rules


The engine uses libGDX.

Prefer libGDX utilities when available.


Use:

```

AssetManager

SpriteBatch

TextureRegion

TextureAtlas

BitmapFont

Vector2

Rectangle

Array

ObjectMap

ObjectSet

```


Avoid replacing libGDX collections with Java collections without a reason.


---

# Rendering Rules


When changing how entities are drawn, read first:

```

docs/system-renderowania.md

```

It covers which setting decides the renderer mode (the global one wins over the
entity's own declaration), and the rule that an entity with no usable atlas
degrades to procedural drawing instead of throwing.


Rendering code should:

- reuse SpriteBatch,
- avoid allocations,
- use TextureRegion where possible,
- dispose resources correctly.


Avoid:


```

new Texture()

```

inside gameplay loops.


Resources should be managed through existing asset systems.


---

# Memory Management


The engine targets long-running gameplay sessions.


Avoid allocations inside:

```

render()

update()

tick()

````


Avoid:


```java
new Vector2()
````

every frame.

Avoid:

```java
stream()
filter()
map()
collect()
```

inside high-frequency loops.

Prefer:

* object reuse,
* pooling,
* cached values.

---

# Disposable Resources

Objects implementing:

```
Disposable
```

must be disposed correctly.

Examples:

* textures,
* fonts,
* sprite batches,
* frame buffers,
* asset resources.

Never introduce resource leaks.

---

# Asset Pipeline

Assets are separated into categories.

Main structure:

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

---

# Asset Rules

Never:

* duplicate assets,
* hardcode absolute paths,
* put generated files beside source assets,
* bypass AssetManager.

Prefer:

* existing directory conventions,
* existing naming patterns,
* reusable assets.

---

# Texture Organization

Textures:

```
assets/data/textures
```

Entity textures:

```
assets/data/textures/entities
```

Weapon textures:

```
assets/data/textures/weapons
```

Projectile textures:

```
assets/data/textures/entities/projectiles
```

Raw source assets should remain separated:

Example:

```
raw/

raw_atlasses/
```

---

# Audio Organization

When modifying anything that plays sound, read first:

```
docs/system-dzwieku.md
```

It covers the four different path-resolution rules (mixing them up fails silently),
what actually plays today, and the agreed design for probability and concurrency limits.

Audio root:

```
assets/audio
```

Structure:

```
audio/

├── ambience

├── entities

├── music

└── sfx
```

Entity sounds:

```
audio/entities/<category>/<entity>
```

Example:

```
audio/entities/weapons/flamethrower
```

---

# Prefab Creation Workflow

When adding a new gameplay object:

Follow this order:

```
Documentation

↓

Schema

↓

Configuration

↓

Prefab

↓

Assets

↓

Components

↓

Systems

↓

Tests
```

---

# Creating A New Weapon

Required checks:

Read:

```
docs/system-broni.md
docs/architektura-bron-amunicja-pocisk.md
```

Check:

```
weapon.schema.json

ammo.schema.json

projectile.schema.json
```

Create:

```
assets/entities/prefabs/WEAPON_<name>
```

Verify:

```
Textures

Audio

Projectile

HUD integration

Configuration
```

---

# Creating A New Enemy

Workflow:

```
Read enemy documentation

↓

Find similar enemy prefab

↓

Create configuration

↓

Create prefab

↓

Add components

↓

Configure AI

↓

Add assets

↓

Add tests
```

AI must use existing:

```
engine/ai
```

Do not create enemy-specific AI systems unless necessary.

---

# Creating A New Map

Maps must be self-contained.

Structure:

```
assets/world/maps/<name>
```

Possible content:

```
audio/

backgrounds/

data/

nav/

scripts/

tilesets/
```

Avoid:

* global map-specific files,
* duplicated resources.

---

# Configuration Rules

Configuration is part of the architecture.

Before changing configuration:

Check:

```
docs/schemas
```

Rules:

* update schema first,
* update model classes,
* update loaders,
* update documentation.

Never add undocumented JSON fields.

---

# MANDATORY — Config ↔ Schema ↔ Docs Must Stay In Sync

This is a hard rule, not a suggestion.

Whenever you **add a new config value** OR **modify an existing config key**
(rename, change type, change default, change semantics) in ANY configuration
source — including:

```
assets/data/configs/game.json          (GameplayConfig)
assets/data/configs/engine.toml         (EngineConfig)
assets/data/configs/hud-layout.json     (HUDLayoutConfig)
assets/entities/prefabs/**              (prefabs)
assets/entities/templates/**            (templates)
```

you MUST, as part of the SAME change, also:

1. update the corresponding JSON Schema in `docs/schemas/`,
2. update the corresponding documentation in `docs/`.

A config change that updates only the model class or the JSON file — leaving
the schema or the documentation stale — is INCOMPLETE and must not be
committed.

Before finishing any config-touching task, verify three-way parity:

```
Model class  ⟷  JSON Schema  ⟷  Documentation
```

If any of the three is out of sync, the task is not done.

---

# JSON Schema Rules

Schemas are contracts.

Example:

```
JSON file

↓

Schema validation

↓

Loader

↓

Model

↓

Runtime
```

Breaking schemas requires considering:

* existing assets,
* save compatibility,
* migration needs.

---

# Java Coding Standards

Follow standard Java practices.

Prefer:

* small classes,
* clear responsibilities,
* composition,
* dependency injection through existing patterns.

Avoid:

* god classes,
* static global state,
* unnecessary inheritance,
* duplicated utilities.

---

# Package Rules

Engine code:

```
pl.shooter.engine
```

Game code:

```
pl.shooter.game
```

Do not move game-specific logic into engine packages.

Do not put reusable engine code into game packages.

---

# Refactoring Rules

Before refactoring:

1. Understand current design.
2. Check documentation.
3. Check usage.
4. Make incremental changes.

Never:

* rename public APIs without request,
* move packages unnecessarily,
* rewrite working systems,
* combine unrelated refactors with features.

# Git Workflow


## Before Commit


Always check:


```bash
git status

git diff
````

Verify:

* only intended files changed,
* no generated files included,
* no temporary files included,
* no debug code remains.

---

# Commit Message Rules

Use safe syntax for multiline commit messages.

Correct:

```bash
git commit \
-m "Add configurable HUD support" \
-m "Implement configurable layout handling." \
-m "Update rendering integration."
```

or:

```bash
git commit -m "Title" -m "Body line 1." -m "Body line 2."
```

Rules:

* first `-m` argument is the title,
* every following `-m` argument is a body line.

Do not use shell multiline strings.

Avoid:

```bash
git commit -m "
Title

Body
"
```

---

# Commit Title Style

Use imperative form.

Good:

```
Add weapon reload system

Fix collision detection

Refactor HUD rendering

Update entity schema
```

Avoid:

```
Added new stuff

Changes

Fixes
```

---

# Feature Implementation Workflow

When implementing a new feature:

## Phase 1 — Analysis

Before coding:

1. Identify affected subsystem.
2. Read documentation.
3. Search existing implementation.
4. Find similar feature.
5. Identify required assets.
6. Identify configuration changes.

---

## Phase 2 — Design

Check:

```
Can existing systems handle this?

Can existing components be reused?

Can configuration express this?

Does a schema need modification?
```

Avoid creating new architecture unless necessary.

---

## Phase 3 — Implementation

Follow:

```
Schema

↓

Configuration

↓

Prefab

↓

Components

↓

Systems

↓

Rendering

↓

Audio

↓

Tests
```

Not every feature requires every step, but the order should be considered.

---

# Adding New ECS Feature

Checklist:

```
[ ] Existing components checked

[ ] Existing systems checked

[ ] New component justified

[ ] New system justified

[ ] Documentation updated

[ ] Tests added
```

---

# Adding New Configuration Option

Checklist:

```
[ ] JSON schema updated

[ ] Configuration model updated

[ ] Loader updated

[ ] Default value considered

[ ] Existing configs checked

[ ] Documentation updated
```

---

# Adding New Asset

Checklist:

```
[ ] Correct asset category

[ ] Correct naming convention

[ ] Correct directory

[ ] No duplicated resource

[ ] Configuration reference added if needed
```

---

# AI Assistant Behaviour Rules

Claude should:

* inspect before modifying,
* prefer existing solutions,
* follow architecture,
* preserve naming conventions,
* minimize changes,
* explain architectural decisions when needed,
* update documentation when architecture changes.

---

# Claude Must Not

Never:

```
❌ Create duplicate systems

❌ Ignore existing documentation

❌ Hardcode gameplay data

❌ Add dependencies without reason

❌ Modify generated build output

❌ Rename packages without request

❌ Rewrite unrelated code

❌ Introduce unnecessary abstraction

❌ Bypass configuration system

❌ Bypass ECS architecture
```

---

# Search Strategy

When looking for functionality:

Use this order:

```
1. Documentation

↓

2. Existing implementation

↓

3. Similar feature

↓

4. Tests

↓

5. New implementation
```

Do not immediately create new code.

---

# Documentation Updates

Documentation should evolve together with architecture.

Update documentation when:

* introducing new subsystem,
* changing architecture,
* changing data format,
* changing asset conventions,
* changing workflows.

Relevant locations:

```
docs/

docs/schemas/

docs/tasks/
```

---

# Future AI Documentation

Detailed AI workflows should be stored separately.

Recommended location:

```
docs/claude/
```

Examples:

```
docs/claude/

├── adding-weapon.md

├── adding-enemy.md

├── adding-projectile.md

├── adding-map.md

├── adding-hud-element.md

├── creating-prefab.md

├── adding-config-option.md

└── debugging.md
```

The main `CLAUDE.md` should only point to these documents.

---

# Definition Of Done

A task is complete when:

```
[ ] Code compiles

[ ] Tests pass

[ ] Existing architecture preserved

[ ] Documentation checked

[ ] Configuration validated

[ ] Project metadata regenerated (./gradlew -p tools/project-inspector run)
    — required whenever classes are added or removed; CI fails otherwise

[ ] Assets follow conventions

[ ] No unnecessary allocations introduced

[ ] No debug code remains

[ ] Git commit follows project rules
```

---

# Final Rule

When uncertain:

Prefer:

```
Existing architecture

over

New implementation
```

Prefer:

```
Configuration

over

Hardcoded values
```

Prefer:

```
Composition

over

Inheritance
```

Prefer:

```
Documentation

over

Assumptions
```
