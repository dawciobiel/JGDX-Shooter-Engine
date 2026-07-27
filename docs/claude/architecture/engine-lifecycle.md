# Engine Lifecycle Architecture

## Purpose

This document describes the application lifecycle of JGDX-Shooter-Engine.

The lifecycle defines initialization order, runtime execution and shutdown sequence.

Main principle:

```

Initialization order matters.

Systems must receive dependencies before they are used.

```

---

# Lifecycle Overview

High-level flow:

```

Application Start

```

    |

    v

```

Engine Initialization

```

    |

    v

```

Game Context Creation

```

    |

    v

```

Configuration Loading

```

    |

    v

```

Resource Initialization

```

    |

    v

```

World Loading

```

    |

    v

```

Entity Creation

```

    |

    v

```

Game Loop

```

    |

    v

```

Shutdown

```

---

# Application Startup

The application entry point is responsible for:

- creating engine instance,
- initializing LibGDX runtime,
- starting game lifecycle.

It should not contain gameplay logic.

---

# Game Context Initialization

Main class:

```

engine/context/GameContext.java

```

Purpose:

- provide shared engine services,
- keep subsystem dependencies together,
- avoid global singleton usage.

Example services:

```

EntityManager

EventBus

ResourceManager

ConfigurationManager

AudioManager

```

---

# Configuration Phase

Configuration should be loaded before gameplay systems start.

Flow:

```

Configuration Files

```

    |

    v

```

Config Loader

```

    |

    v

```

Configuration Models

```

    |

    v

```

Engine Setup

```

Examples:

```

engine.toml

gameplay_config.json

hud-layout.json

```

---

# Resource Initialization

Resources should be prepared before systems require them.

Flow:

```

Asset Manager

```

    |

    v

```

Textures

Sounds

Shaders

Fonts

```

Gameplay code should not load resources during runtime.

---

# ECS Initialization

After core services exist:

```

EntityManager

```

    |

    v

```

Components

```

    |

    v

```

Systems

```

Systems should be registered before the game loop starts.

---

# System Registration

Systems are created and registered during initialization.

Example:

```

InputSystem

MovementSystem

CollisionSystem

CombatSystem

AISystem

RenderSystem

UISystem

```

Systems should receive required dependencies through constructors or context.

---

# World Loading

World loading happens after:

- resources are available,
- ECS is initialized,
- systems exist.

Flow:

```

Map File

```

    |

    v

```

World Loader

```

    |

    v

```

EntityFactory

```

    |

    v

```

ECS Entities

```

---

# Entity Creation

Entities should be created through:

```

EntityFactory

```

not directly.

Flow:

```

Prefab

```

    |

    v

```

EntityFactory

```

    |

    v

```

Entity + Components

```

---

# Game Loop

Runtime execution follows:

```

Input

```

|

v

```

AI

```

|

v

```

Movement

```

|

v

```

Collision

```

|

v

```

Combat

```

|

v

```

Effects

```

|

v

```

Rendering

```

|

v

```

UI

```

Exact order depends on implementation.

Systems should remain independent.

---

# Event Processing

Events are processed during runtime.

Example:

```

CombatSystem

```

    |

    v

```

ShootEvent

```

    |

    v

```

SoundSystem

```

    |

    v

```

UISystem

```

Events should not replace components.

---

# Update Rules

During the game loop:

DO:

- process current state,
- update components,
- publish events.

Avoid:

- creating unnecessary objects,
- loading resources,
- rebuilding static data.

---

# Shutdown Sequence

Shutdown should release resources in reverse dependency order.

Example:

```

Stop Game Loop

```

    |

    v

```

Save State

```

    |

    v

```

Dispose Systems

```

    |

    v

```

Dispose Resources

```

    |

    v

```

Exit Application

```

---

# Error Handling During Startup

Startup errors should fail early.

Examples:

- missing configuration,
- invalid schema,
- missing required resource,
- broken prefab.

Do not continue with partially initialized engine state.

---

# Adding New System

Before adding a system:

1. Define responsibility.

2. Check if existing system can handle functionality.

3. Decide initialization dependencies.

4. Register system.

5. Add tests.

6. Update documentation.

---

# Common Mistakes

## Initializing Too Early

Bad:

```

System created before GameContext

```

Problem:

Missing dependencies.

---

## Loading Resources In Systems

Bad:

```

CombatSystem loads weapon texture

```

Better:

```

ResourceManager provides resource

```

---

## Creating Entities During Rendering

Bad:

```

RenderSystem creates entities

```

Rendering should only display state.

---

## Circular Dependencies

Bad:

```

System A needs System B

System B needs System A

```

Use:

- EventBus,
- shared context,
- component state.

---

# Rules For Claude

When modifying engine lifecycle:

DO:

- respect initialization order,
- use GameContext,
- register systems explicitly,
- load resources centrally,
- create entities through factories.

DO NOT:

- create hidden global managers,
- load assets inside gameplay systems,
- initialize systems randomly,
- bypass lifecycle management.
