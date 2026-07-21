# Project Structure

## Purpose

This document describes the organization of JGDX-Shooter-Engine.

Before creating new files, check this structure and place code in the correct package.

The project follows separation between:

- engine code,
- game-specific code,
- assets,
- configuration,
- documentation,
- tests.

---

# Root Directory

Main directories:

```

assets/
docs/
src/
scripts/
tools/
logs/
saves/
build/

```

---

# Source Structure

Main source:

```

src/main/java/

```

Tests:

```

src/test/java/

```

Resources:

```

src/main/resources/

```

---

# Java Packages

Base package:

```

pl.shooter

```

---

# Engine Package

Location:

```

pl.shooter.engine

```

Contains reusable engine functionality.

Main areas:

```

ai/
assets/
config/
context/
ecs/
events/
graphics/
hud/
input/
logging/
narrative/
save/
state/
util/
utils/
world/

```

---

# ECS Package

Location:

```

pl.shooter.engine.ecs

```

Responsible for Entity Component System.

Structure:

```

ecs/

├── components/
├── systems/
├── Entity.java
├── EntityManager.java
├── EntityFactory.java
├── EntityTemplate.java
├── Component.java
└── GameSystem.java

```

---

## Components

Location:

```

pl.shooter.engine.ecs.components

```

Components contain entity data.

Examples:

```

HealthComponent

TransformComponent

WeaponComponent

AIComponent

```

Do not put gameplay logic here.

---

## Systems

Location:

```

pl.shooter.engine.ecs.systems

```

Systems implement behaviour.

Examples:

```

MovementSystem

CombatSystem

AISystem

RenderSystem

```

Systems process entities through components.

---

# AI Package

Location:

```

pl.shooter.engine.ai

```

Contains AI logic.

Related:

```

ecs/components/ai/

ecs/systems/

ai/btree/

```

Includes:

- behaviour trees,
- pathfinding,
- decision making.

---

# Configuration Package

Location:

```

pl.shooter.engine.config

```

Responsible for loading configuration.

Structure:

```

config/

├── loader/
└── models/

```

Related files:

```

assets/data/configs/

docs/schemas/

```

---

# HUD Package

Location:

```

pl.shooter.engine.hud

```

Contains configurable HUD system.

Main classes:

```

HUDPosition

IconElement

PanelElement

TextElement

TextGroupElement

```

HUD layout:

```

assets/data/configs/hud-layout.json

```

---

# World Package

Location:

```

pl.shooter.engine.world

```

Responsible for game world.

Contains:

```

tmj/

```

Map resources:

```

assets/world/

```

Related systems:

```

MapSystem

TriggerSystem

PathfindingSystem

```

---

# Events Package

Location:

```

pl.shooter.engine.events

```

Contains event-driven communication.

Examples:

```

Event

EventBus

EventHandler

ShootEvent

DeathEvent

DamageEvent

```

Systems should communicate through events when appropriate.

---

# Game Package

Location:

```

pl.shooter.game

```

Contains game-specific code.

Example:

```

states/
DesktopLauncher

```

Game package may depend on engine.

Engine should not depend on game.

---

# Debug Package

Location:

```

pl.shooter.debug

```

Contains debugging tools.

Use existing debug utilities before creating temporary debugging code.

---

# Resources

Location:

```

src/main/resources/

```

Current resources:

```

logback.xml

```

Used for application configuration.

---

# Assets Structure

Location:

```

assets/

```

Main categories:

```

audio/
data/
dev/
entities/
lang/
shaders/
ui/
world/

```

---

# Audio

Location:

```

assets/audio/

```

Contains:

```

ambience/
entities/
music/
sfx/

```

Entity-specific sounds:

```

audio/entities/

```

---

# Data

Location:

```

assets/data/

```

Contains:

```

configs/
dialogues/
fonts/
materials/
particles/
prefabs/
textures/

```

---

# Entities

Location:

```

assets/entities/

```

Contains:

```

prefabs/
templates/
scripts/
data/
ai/

```

Prefabs are the main way of creating game objects.

---

# World

Location:

```

assets/world/

```

Contains:

```

maps/
tilesets/

```

Each map may contain:

```

audio/
backgrounds/
data/
nav/
scripts/
tilesets/

```

---

# Documentation

Location:

```

docs/

```

Contains:

```

architecture/
schemas/
tasks/
game-objects/

```

Important:

```

docs/schemas/

```

contains JSON schemas for configuration validation.

---

# Test Structure

Location:

```

src/test/java/

```

Tests follow the same package structure as production code.

Example:

Production:

```

pl.shooter.engine.ecs

```

Test:

```

pl.shooter.engine.ecs

```

---

# Rules For Claude

Before creating a new file:

DO:

- identify correct package,
- check existing similar classes,
- follow existing naming,
- reuse existing architecture.

DO NOT:

- create new top-level packages without reason,
- put engine code into game package,
- put configuration into Java classes,
- create duplicate utilities,
- ignore existing project structure.
