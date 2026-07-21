# Claude Development Documentation

## Purpose

This directory contains architectural documentation and development workflows for JGDX-Shooter-Engine.

These documents provide context for AI-assisted development and maintain architectural consistency.

The documentation describes:

- engine architecture,
- subsystem responsibilities,
- development workflows,
- debugging practices.

---

# Reading Order

When starting work on the project, read documents in this order:

1. Project structure
2. ECS architecture
3. Game context
4. Resource management
5. Configuration system
6. Event system
7. World system
8. Subsystem documentation
9. Development workflows

---

# Architecture Documentation

## Core Architecture

### Project Structure

```

architecture/project-structure.md

```

Overview of:

- source layout,
- assets,
- documentation,
- build structure.

---

### ECS Architecture

```

architecture/ecs-overview.md
architecture/ecs-architecture.md
architecture/ecs-system.md

```

Describes:

- entities,
- components,
- systems,
- ECS rules.

---

### Game Context

```

architecture/game-context.md

```

Describes:

- shared engine context,
- service access,
- subsystem communication.

---

# Engine Systems

## AI System

```

architecture/ai-system.md

```

Covers:

- behaviour trees,
- navigation,
- AI components,
- decision systems.

---

## Combat System

```

architecture/combat-system.md

```

Covers:

- weapons,
- projectiles,
- damage,
- combat flow.

---

## Event System

```

architecture/event-system.md

```

Covers:

- EventBus,
- events,
- system communication.

---

## Resource System

```

architecture/resource-system.md
architecture/resource-management.md
architecture/asset-pipeline.md

```

Covers:

- assets,
- loading,
- caching,
- resource lifetime.

---

## Configuration System

```

architecture/configuration-system.md

```

Covers:

- JSON/TOML configuration,
- schemas,
- models,
- data-driven design.

---

## World System

```

architecture/world-system.md

```

Covers:

- maps,
- TMJ,
- spawning,
- world lifecycle.

---

## HUD System

```

architecture/hud-system.md

```

Covers:

- HUD elements,
- layout configuration,
- rendering.

---

## Save System

```

architecture/save-system.md

```

Covers:

- persistence,
- save data,
- restoration.

---

## Testing Architecture

```

architecture/testing-architecture.md

```

Covers:

- JUnit 5,
- Mockito,
- ECS testing,
- configuration testing.

---

# Debugging

## Logging System

```

debugging/logging-system.md

```

Covers:

- logging rules,
- log levels,
- debugging practices.

---

# Development Workflows

Workflows describe standard procedures.

## Creating Components

```

workflows/adding-new-component.md

```

---

## Creating Systems

```

workflows/adding-new-system.md

```

---

## Creating Entities

```

workflows/adding-new-entity.md

```

---

## Creating Enemies

```

workflows/adding-new-enemy.md

```

---

## Creating Weapons

```

workflows/adding-new-weapon.md

```

---

## Creating Maps

```

workflows/adding-new-map.md

```

---

## Creating HUD Elements

```

workflows/adding-new-hud-element.md
workflows/adding-hud-element.md

```

---

## Creating Prefabs

```

workflows/creating-prefab.md

```

---

# Development Rules Summary

When modifying the engine:

DO:

- follow ECS architecture,
- use existing systems,
- use configuration instead of hardcoded values,
- use EventBus for subsystem communication,
- keep resources centralized,
- update schemas when adding configuration.

DO NOT:

- bypass ECS,
- create duplicate managers,
- hardcode gameplay data,
- load resources directly in gameplay classes,
- create unnecessary dependencies between systems.

---

# Documentation Maintenance

When adding a new major subsystem:

1. Create architecture documentation.
2. Add workflow documentation if needed.
3. Update this README.
4. Keep examples synchronized with code.

---

## Engine Lifecycle

```

architecture/engine-lifecycle.md

```

Covers:

- startup sequence,
- GameContext initialization,
- configuration loading,
- resource initialization,
- ECS startup,
- game loop,
- shutdown sequence.

---

# Performance Architecture

architecture/performance-architecture.md
