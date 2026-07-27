# Adding New ECS System Workflow

## Purpose

This document describes the standard process for adding a new ECS system to JGDX-Shooter-Engine.

The engine uses a data-oriented ECS architecture.

The main principle:

```

Components store data.

Systems process components.

Entities are compositions of components.

```

A system should implement behaviour, not store entity state.

---

# System Creation Decision

Before creating a new system ask:

1. Does an existing system already provide this functionality?
2. Is this really a separate responsibility?
3. Which components will this system process?
4. What is the update lifecycle of this system?

Avoid creating systems only to wrap small helper methods.

---

# System Location

Systems are located in:

```

src/main/java/pl/shooter/engine/ecs/systems/

```

Examples:

```

AISystem

CombatSystem

DamageSystem

MovementSystem

RenderSystem

ProjectileSystem

SpawningSystem

```

---

# System Responsibilities

A system should:

- query entities,
- read components,
- modify component state,
- publish events if required.

A system should NOT:

- own entity data,
- create unrelated managers,
- directly control other systems.

---

# System Flow

Typical execution:

```

Game Loop

```

|

v

```

System.update()

```

|

v

```

Query entities

```

|

v

```

Process components

```

|

v

```

Modify state

```

|

v

```

Publish events

```

---

# Step 1 - Define Responsibility

A system should have one clear purpose.

Good examples:

```

DamageSystem

Responsible for:

* applying damage
* health reduction
* death triggering

```

```

MovementSystem

Responsible for:

* position updates
* velocity processing

```

```

RenderSystem

Responsible for:

* drawing entities

```

---

Avoid:

```

GameSystem

does everything:

* AI
* rendering
* physics
* combat

```

---

# Step 2 - Identify Required Components

Before creating a system determine required components.

Example:

Movement:

```

TransformComponent

*

VelocityComponent

```

Combat:

```

WeaponComponent

*

AttackComponent

```

AI:

```

AIComponent

*

BehaviorTreeComponent

```

---

# Step 3 - Create System Class

Location:

```

pl.shooter.engine.ecs.systems

````

Basic structure:

```java
public class ExampleSystem implements GameSystem {

    @Override
    public void update(float delta) {

    }
}
````

The system should contain:

- processing logic,
- queries,
- event handling.

Avoid storing entity-specific state.

---

# Step 4 - Entity Query

Systems should operate on component composition.

Example:

```
Entity has:

TransformComponent

VelocityComponent
```

Then:

```
MovementSystem
```

processes it.

Do not identify entities by name:

Bad:

```java
if(entity.name.equals("player"))
```

Prefer:

```
required components
```

---

# Step 5 - Register System

After creation:

Register the system in the engine initialization flow.

Check existing system registration.

Do not create separate system managers.

---

# Step 6 - Events

Systems communicate through:

```
pl.shooter.engine.events
```

Examples:

Combat:

```
ShootEvent
DeathEvent
DamageEvent
```

Interaction:

```
InteractionEvent
```

Map:

```
MapCompletedEvent
```

Prefer:

```
System

 -> EventBus

 -> Other systems
```

Avoid:

```
System A

calls

System B
```

---

# Step 7 - Configuration Support

If the system introduces configurable values:

Update:

```
assets/data/configs/
```

and:

```
docs/schemas/
```

Examples:

```
engine_config.schema.json

gameplay_config.schema.json
```

---

# Step 8 - Testing

Tests belong in:

```
src/test/java/pl/shooter/engine/
```

Possible areas:

```
ecs/systems/
```

Test:

- state changes,
- entity processing,
- event generation,
- edge cases.

---

# Example: Adding RegenerationSystem

Requirement:

Entities regenerate health over time.

---

Existing:

```
HealthComponent
```

contains:

```
currentHealth

maxHealth
```

---

Create:

```
RegenerationSystem
```

Processing:

```
HealthComponent

+

RegenerationComponent
```

---

Update:

```
EntityFactory

or

EntityTemplate
```

to attach component.

---

Test:

```
health increases over time
```

---

# System Ordering

Some systems depend on previous processing.

Example:

```
InputSystem

      |

      v

MovementSystem

      |

      v

CollisionSystem

      |

      v

DamageSystem

      |

      v

RenderSystem
```

When adding a system:

check where it belongs in the update pipeline.

---

# Common Mistakes

## Creating Manager Classes

Avoid:

```
EnemyManager

WeaponManager

DamageManager
```

Prefer:

```
System

+

Components
```

---

## System Doing Too Much

Bad:

```
CombatSystem

handles:

- shooting
- rendering
- audio
- AI
```

Better:

```
CombatSystem

only combat


SoundSystem

audio


AISystem

decisions
```

---

## Direct System Dependencies

Avoid:

```java
combatSystem.call(soundSystem)
```

Prefer:

```
EventBus
```

---

## Storing Entity State

Bad:

```java
Map<Entity, Integer> health;
```

Health belongs in:

```
HealthComponent
```

---

# Rules For Claude

When adding a system:

DO:

- define one responsibility,
- process components,
- use EventBus,
- respect system order,
- add tests.

DO NOT:

- create manager classes,
- store entity state,
- call other systems directly,
- duplicate existing functionality,
- mix unrelated responsibilities.
