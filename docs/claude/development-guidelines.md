# Development Guidelines

## Purpose

This document defines general development rules for JGDX-Shooter-Engine.

These rules apply to all code changes.

The goal is to maintain:

- clean architecture,
- ECS consistency,
- data-driven design,
- maintainable code,
- predictable behaviour.

---

# Technology Rules

## Language

Project uses:

```

Java 21

```

Follow modern Java practices.

Prefer:

- immutable data where possible,
- clear naming,
- small focused classes,
- composition over inheritance.

Avoid unnecessary complexity.

---

## Build System

Project uses:

```

Gradle Kotlin DSL

```

Main build file:

```

build.gradle.kts

```

Do not introduce another build system.

---

## Game Framework

Project uses:

```

com.badlogicgames.gdx

```

(libGDX)

Follow libGDX lifecycle patterns.

Avoid fighting the framework.

---

# Architecture Rules

## ECS First

The engine uses Entity Component System architecture.

Main packages:

```

pl.shooter.engine.ecs

```

Core concepts:

```

Entity

Component

GameSystem

```

---

## Components

Components contain data.

Example:

```

HealthComponent

TransformComponent

WeaponComponent

```

Components should NOT:

- contain complex gameplay logic,
- call other systems,
- control other entities.

---

## Systems

Systems contain behaviour.

Example:

```

CombatSystem

MovementSystem

AISystem

```

Systems should:

- process components,
- react to events,
- update entity state.

Avoid putting gameplay logic into components.

---

# Data Driven Design

Gameplay data belongs in:

```

assets/

```

or configuration files.

Examples:

- weapons,
- enemies,
- entities,
- maps,
- HUD layouts.

Avoid hardcoding:

- damage,
- health,
- speeds,
- asset paths,
- gameplay parameters.

---

# Entity Creation

Entities should be created through:

```

EntityFactory

```

Preferred flow:

```

configuration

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

````

Avoid:

```java
new Entity()
````

inside gameplay systems.

---

# Event Communication

The engine uses events:

```
pl.shooter.engine.events
```

Examples:

```
ShootEvent

DamageEvent

DeathEvent

TriggerEvent
```

Prefer:

```
System

 |

 v

EventBus

 |

 v

System
```

Avoid:

```
System A

directly calls

System B
```

unless there is a strong architectural reason.

---

# Package Dependencies

Preferred dependency direction:

```
game

 |

 v

engine

 |

 v

ecs / core
```

Engine code should not depend on game-specific classes.

Avoid circular dependencies.

---

# Adding New Features

Before creating new classes:

Check:

1. Existing components.
2. Existing systems.
3. Existing events.
4. Existing configuration.
5. Existing assets.

Prefer extending existing architecture.

---

# Refactoring Rules

When refactoring:

DO:

- make small changes,
- preserve behaviour,
- keep commits focused,
- update documentation.

DO NOT:

- rewrite entire subsystems without need,
- mix refactoring with feature changes,
- remove architecture patterns without discussion.

---

# Code Style

Prefer:

- descriptive names,
- explicit code,
- readable methods.

Avoid:

- cryptic abbreviations,
- unnecessary one-line tricks,
- excessive inheritance.

---

# Error Handling

Use existing logging:

```
SLF4J
+
Logback
```

Avoid:

```java
System.out.println()
```

for application logging.

---

# Testing

Tests are located:

```
src/test/java/
```

Use:

```
JUnit 5
Mockito
```

When adding functionality:

add tests for:

- important logic,
- edge cases,
- regressions.

---

# Assets

Follow existing structure:

```
assets/
```

Do not create random asset locations.

Examples:

```
assets/audio/

assets/data/

assets/entities/

assets/world/

assets/ui/
```

---

# Documentation

When changing architecture:

update:

```
docs/
```

Relevant documentation should stay synchronized with code.

---

# Git Rules

Keep commits focused.

Use safe multiline commit syntax:

```bash
git commit -m "Title" -m "First body line." -m "Second body line."
```

Avoid:

```bash
git commit -m "
message
with multiple lines
"
```

because shell escaping may cause problems.

---

# Rules For Claude

Always:

- understand existing architecture first,
- search for existing solutions,
- prefer extension over duplication,
- keep ECS boundaries,
- respect configuration-driven design,
- update documentation when architecture changes.

Never:

- create unnecessary managers,
- bypass EntityFactory,
- put gameplay logic in components,
- hardcode game data,
- create duplicate systems,
- ignore existing documentation.
