# ECS System Architecture

## Purpose

This document describes the Entity Component System architecture used by JGDX-Shooter-Engine.

The engine is based on ECS principles.

Main rule:

```

Entities define identity.

Components define data.

Systems define behaviour.

```

Do not move gameplay logic into entities or components.

---

# ECS Package Structure

Main location:

```

src/main/java/pl/shooter/engine/ecs/

```

Main classes:

```

Entity.java

Component.java

EntityManager.java

EntityFactory.java

EntityTemplate.java

GameSystem.java

```

---

# ECS Overview

Runtime architecture:

```

Entity

|

+----------------+

|                |

Components      Systems

|                |

+-------+--------+

```

      |

      v

 Game state

```

```

---

# Entity

Class:

```

pl.shooter.engine.ecs.Entity

```

An entity represents a game object identity.

Examples:

```

player

enemy

weapon

projectile

pickup

door

```

Entity should contain:

- identifier,
- component collection.

Entity should NOT contain:

- movement logic,
- rendering code,
- combat logic.

---

# Component

Class:

```

pl.shooter.engine.ecs.Component

```

Components store data.

Examples:

```

TransformComponent

HealthComponent

WeaponComponent

AIComponent

RendererComponent

```

A component should be:

- small,
- focused,
- data-oriented.

---

# Component Rules

Good:

```

HealthComponent

contains:

current health

maximum health

```

Bad:

```

HealthComponent

contains:

takeDamage()

die()

spawnEffect()

```

Behaviour belongs to systems.

---

# EntityManager

Class:

```

pl.shooter.engine.ecs.EntityManager

```

Responsibilities:

- create entities,
- remove entities,
- store entities,
- provide entity lookup.

Systems should use EntityManager.

---

# EntityFactory

Class:

```

pl.shooter.engine.ecs.EntityFactory

```

Responsible for creating entities from templates.

Flow:

```

Prefab

|

v

EntityFactory

|

v

Entity

|

v

Components attached

```

---

# EntityTemplate

Class:

```

pl.shooter.engine.ecs.EntityTemplate

```

Represents reusable entity definitions.

Templates are connected with:

```

assets/entities/prefabs/

```

Example:

```

ENEMY_zombie_runner

PLAYER_soldier

WEAPON_railgun_std

```

---

# Systems

Base class:

```

GameSystem

```

Systems process entities containing required components.

Examples:

```

MovementSystem

RenderSystem

CombatSystem

AISystem

```

---

# System Responsibilities

Each system should:

- process specific behaviour,
- operate on components,
- communicate through events.

A system should NOT:

- own unrelated state,
- directly control other systems,
- contain configuration data.

---

# Existing Systems

Important systems:

## Movement

```

MovementSystem

SteeringSystem

```

Responsible for:

- position updates,
- velocity,
- movement behaviour.

---

## Rendering

```

RenderSystem

AnimationSystem

```

Responsible for:

- drawing entities,
- animations,
- visual state.

---

## Combat

```

CombatSystem

ProjectileSystem

DamageSystem

```

Responsible for:

- attacks,
- projectiles,
- damage processing.

---

## AI

```

AISystem

BehaviorTreeSystem

DecisionSystem

PathfindingSystem

```

Responsible for:

- decisions,
- behaviour,
- navigation.

---

## World

```

MapSystem

CollisionSystem

TriggerSystem

```

Responsible for:

- environment,
- collisions,
- triggers.

---

# Entity Creation Flow

Example:

Creating enemy:

```

SpawningSystem

```

    |

    v

```

EntityFactory

```

    |

    v

```

ENEMY_zombie_runner prefab

```

    |

    v

```

Entity

```

    |

    v

```

Components added

```

    |

    v

```

Systems process entity

```

---

# Component Composition

Example enemy:

```

Entity: ZombieRunner

Components:

TransformComponent

HealthComponent

AIComponent

BehaviorTreeComponent

MovementTraitComponent

RendererComponent

ColliderComponent

```

The same component can be reused by different entities.

---

# Adding New Component

Before creating a component:

1. Check existing components.
2. Confirm that data cannot fit existing component.
3. Keep responsibility narrow.

Workflow:

```

Create Component

```

    |

    v

```

Attach to Entity

```

    |

    v

```

Update System

```

    |

    v

```

Add Tests

```

---

# Adding New System

Create a new system only when:

- behaviour does not fit existing systems,
- responsibility is clearly separated.

Example:

Good:

```

ParticleUpdateSystem

```

because particles have separate lifecycle.

Bad:

```

ZombieSystem

```

because enemy behaviour belongs to AI components and systems.

---

# ECS And Configuration

Entities should be created from data.

Preferred:

```

Prefab

*

Components

*

EntityFactory

````

Avoid:

```java
new ZombieEnemy();
````

---

# ECS And Events

Systems communicate through EventBus.

Preferred:

```
CombatSystem

        |

        v

ShootEvent

        |

        v

SoundSystem
```

Avoid:

```
CombatSystem

        |

        v

SoundSystem.play()
```

---

# ECS Runtime State

Runtime state belongs in components.

Examples:

```
current position

current health

current ammo

current target
```

Do not store entity state inside systems.

Bad:

```
AISystem

Map<Entity, State>
```

Better:

```
AIComponent
```

---

# Testing ECS

Tests should verify:

- entity creation,
- component attachment,
- system processing,
- event communication.

Example:

```
EntityFactory

creates enemy

with correct components
```

---

# Common Mistakes

## God Entity

Bad:

```
EnemyEntity

contains:

movement

combat

AI

rendering
```

Use ECS composition instead.

---

## God Component

Bad:

```
CharacterComponent

contains everything
```

Split responsibilities.

---

## God System

Bad:

```
GameSystem

handles:

AI

combat

rendering

audio
```

Keep systems focused.

---

## Direct System Dependencies

Bad:

```java
CombatSystem -> SoundSystem
```

Better:

```
EventBus
```

---

# Rules For Claude

When modifying ECS:

DO:

- use entities as identifiers,
- keep components data-only,
- keep systems focused,
- use EntityFactory,
- use prefabs,
- communicate with events.

DO NOT:

- create traditional entity subclasses,
- put logic in components,
- store runtime state in systems,
- bypass EntityFactory,
- create monolithic systems.
