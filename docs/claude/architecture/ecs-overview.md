# ECS Architecture Overview

## Purpose

This document describes the Entity Component System architecture used in JGDX-Shooter-Engine.

The engine uses a data-oriented ECS design.

Main principles:

```

Entity = identity

Component = data

System = behaviour

```

The architecture separates:

- game state,
- data storage,
- processing logic.

---

# Core ECS Packages

Location:

```

src/main/java/pl/shooter/engine/ecs/

```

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
├── GameSystem.java
└── EntityRole.java

```

---

# Entity

Class:

```

pl.shooter.engine.ecs.Entity

```

An Entity represents a unique object in the game world.

Examples:

- player,
- enemy,
- weapon,
- projectile,
- pickup,
- trigger.

Entity does not contain gameplay logic.

Entity should contain:

- identifier,
- component collection,
- basic metadata.

---

# Entity Composition

Entities are created by combining components.

Example:

Player:

```

PlayerComponent

*

TransformComponent

*

HealthComponent

*

InventoryComponent

*

WeaponComponent

*

RendererComponent

```

Enemy:

```

AIComponent

*

BehaviorTreeComponent

*

HealthComponent

*

TransformComponent

*

ColliderComponent

```

Projectile:

```

ProjectileComponent

*

TransformComponent

*

VelocityComponent

*

ColliderComponent

```

---

# Component

Base interface:

```

pl.shooter.engine.ecs.Component

```

Components contain data only.

They should NOT:

- execute game logic,
- call systems,
- contain update loops.

---

# Component Categories

## Transform Components

Examples:

```

TransformComponent

VelocityComponent

AttachedToComponent

```

Responsible for:

- position,
- rotation,
- movement state.

---

## Rendering Components

Examples:

```

RendererComponent

ObjectRendererComponent

TextureComponent

AnimationComponent

ParticleComponent

```

Used by:

```

RenderSystem

AnimationSystem

ParticleUpdateSystem

```

---

## Gameplay Components

Examples:

```

HealthComponent

InventoryComponent

ScoreComponent

PlayerStatsComponent

```

Store gameplay data.

---

## Combat Components

Examples:

```

WeaponComponent

WeaponStats

AttackComponent

ProjectileComponent

DamageRequest

```

Used by:

```

CombatSystem

DamageSystem

ProjectileSystem

```

---

## AI Components

Location:

```

ecs/components/ai/

```

Examples:

```

AIComponent

BehaviorTreeComponent

DecisionComponent

MovementTraitComponent

ShootingTraitComponent

MeleeTraitComponent

```

Used by:

```

AISystem

BehaviorTreeSystem

DecisionSystem

```

---

# EntityManager

Class:

```

pl.shooter.engine.ecs.EntityManager

```

Responsible for:

- storing entities,
- creating/removing entities,
- querying entities.

Systems should use EntityManager.

Systems should not maintain their own entity collections.

---

# EntityFactory

Class:

```

pl.shooter.engine.ecs.EntityFactory

```

Responsible for creating entities.

Typical flow:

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

````

Do not create complex entities manually.

Bad:

```java
Entity entity = new Entity();

entity.add(new HealthComponent());

entity.add(new WeaponComponent());

````

Prefer:

```
EntityFactory.create(...)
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

Examples:

```
ENEMY_zombie_runner

WEAPON_railgun_std

PLAYER_soldier
```

---

# Systems

Location:

```
src/main/java/pl/shooter/engine/ecs/systems/
```

Systems process entities.

Examples:

```
AISystem

CombatSystem

DamageSystem

MovementSystem

RenderSystem

SpawningSystem
```

---

# GameSystem

Interface:

```
pl.shooter.engine.ecs.GameSystem
```

Every system follows a common lifecycle.

Typical:

```
update(delta)
```

Systems should:

- query entities,
- process components,
- modify state,
- publish events.

---

# System Responsibilities

## MovementSystem

Uses:

```
TransformComponent

VelocityComponent
```

Responsible for:

- movement updates.

---

## CollisionSystem

Uses:

```
ColliderComponent

TransformComponent
```

Responsible for:

- collision detection.

---

## DamageSystem

Uses:

```
HealthComponent

DamageRequest
```

Responsible for:

- applying damage,
- death processing.

---

## CombatSystem

Uses:

```
WeaponComponent

AttackComponent
```

Responsible for:

- firing,
- attacks.

---

## RenderSystem

Uses:

```
RendererComponent

TextureComponent

TransformComponent
```

Responsible for:

- drawing entities.

---

# Event System Integration

Location:

```
src/main/java/pl/shooter/engine/events/
```

Systems communicate using events.

Main classes:

```
Event

EventBus

EventHandler
```

Examples:

```
ShootEvent

DeathEvent

PickupEvent

ReloadEvent

InteractionEvent
```

Preferred communication:

```
System A

    |

    v

EventBus

    |

    v

System B
```

Avoid direct references:

```
System A

calls

System B
```

---

# GameContext

Class:

```
pl.shooter.engine.context.GameContext
```

Provides shared runtime context.

Contains access to important engine services.

Systems should use context instead of creating duplicate managers.

---

# Update Pipeline

System order matters.

Typical dependency:

```
InputSystem

      |

      v

AISystem

      |

      v

MovementSystem

      |

      v

CollisionSystem

      |

      v

CombatSystem

      |

      v

DamageSystem

      |

      v

RenderSystem
```

When adding a new system:

check dependencies and placement.

---

# Creating New Component

Workflow:

1. Verify existing component cannot be reused.
2. Create component in:

```
ecs/components/
```

1. Add only data.
2. Create or update system.
3. Add tests.

---

# Creating New Entity

Workflow:

1. Create prefab:

```
assets/entities/prefabs/
```

1. Define components.
2. Register required configuration.
3. Load through EntityFactory.
4. Test systems.

---

# Common Mistakes

## Putting Logic In Components

Bad:

```java
health.takeDamage()
```

Prefer:

```
DamageSystem

updates

HealthComponent
```

---

## Creating Managers

Avoid:

```
EnemyManager

WeaponManager

ProjectileManager
```

Prefer:

```
Components

+

Systems
```

---

## Direct System Communication

Avoid:

```java
combatSystem.playSound()
```

Prefer:

```
ShootEvent

+

SoundSystem
```

---

## Duplicating State

Bad:

```
System keeps enemy health map
```

Correct:

```
HealthComponent
```

---

# Rules For Claude

When modifying ECS:

DO:

- keep components as data,
- keep systems focused,
- use EntityFactory,
- use EventBus,
- respect update ordering,
- add tests.

DO NOT:

- put gameplay logic into components,
- create manager classes,
- bypass EntityFactory,
- create direct system dependencies,
- duplicate entity state.
