# Project Context

## Project Overview

**Name**

JGDX-Shooter-Engine

**Purpose**

Reusable top-down shooter engine built with Java and libGDX.

The project emphasizes:

- data-driven gameplay,
- ECS architecture,
- modular systems,
- external configuration,
- maintainability.

---

# Technology Stack

Primary language:

- Java

Game framework:

- libGDX

Build system:

- Gradle (Kotlin DSL)

Configuration:

- TOML
- JSON

Validation:

- JSON Schema

Testing:

- JUnit 5
- Mockito

Logging:

- Logback

---

# Repository Layout

Important directories:

```
src/main/java/
src/main/resources/

assets/

docs/

docs/schemas/

docs/claude/

src/test/java/
```

---

# Source Code Organization

Main package:

```
pl.shooter.engine
```

Major modules include:

- AI
- Assets
- Config
- Context
- ECS
- Events
- HUD
- Input
- Maps
- Navigation
- Rendering
- Resources
- Save
- UI
- Weapons

---

# ECS Overview

The engine uses Entity Component System architecture.

Core concepts:

- Entity
- Component
- System
- EntityManager
- EntityFactory

Systems contain behaviour.

Components contain state.

---

# Configuration

Gameplay should be configuration-driven.

Configuration files are stored in:

```
assets/data/configs/
```

Schemas are stored in:

```
docs/schemas/
```

---

# Documentation

General engine documentation:

```
docs/
```

Claude-specific documentation:

```
docs/claude/
```

---

# Assets

Project assets include:

- textures
- sounds
- music
- particles
- maps
- fonts
- configuration files

Assets are referenced by identifiers instead of absolute paths.

---

# Development Principles

Important principles:

- ECS-first design
- Data-driven gameplay
- Configuration over hardcoded values
- Event-based communication
- Resource centralization
- Modular systems

---

# Current Status

This document should be updated as the engine evolves.

Examples:

- major subsystem additions,
- architectural refactoring,
- important project milestones,
- technology changes.

---

# Related Documentation

See:

- README.md
- CLAUDE.md
- docs/
- docs/claude/
