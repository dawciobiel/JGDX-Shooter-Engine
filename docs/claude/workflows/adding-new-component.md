# Adding New ECS Component Workflow

## Purpose

This document describes the standard process for adding a new ECS component to JGDX-Shooter-Engine.

The engine uses an Entity Component System architecture.

The main principle:

```

Entity

*

Components

*

Systems

=

Gameplay behaviour

```

Components should contain data, while systems should contain behaviour.

---

# Component Creation Decision

Before creating a new component ask:

1. Does existing component already provide this data?
2. Can the functionality be implemented by extending an existing component?
3. Does this data belong to an entity?
4. Which system will consume this component?

Avoid creating components only to store temporary logic.

---

# ECS Structure

Main package:

```

pl.shooter.engine.ecs

```

Important classes:

```

Entity

Component

EntityManager

EntityFactory

EntityTemplate

GameSystem

```

---

# Existing Component Location

Components belong to:

```

src/main/java/pl/shooter/engine/ecs/components/

```

AI related:

```

components/ai/

```

Examples:

```

HealthComponent

WeaponComponent

TransformComponent

ColliderComponent

AIComponent

BehaviorTreeComponent

```

---

# Step 1 - Define Component Responsibility

A component should represent one clear aspect of an entity.

Good examples:

```

HealthComponent

stores:

* current health
* maximum health

```

```

VelocityComponent

stores:

* movement velocity

```

```

WeaponComponent

stores:

* weapon state
* weapon reference

```

---

Avoid:

```

PlayerComponent

stores everything:

* health
* inventory
* weapons
* movement
* AI
* rendering

```

Large components usually indicate poor separation.

---

# Step 2 - Create Component Class

Location:

```

pl.shooter.engine.ecs.components

````

Basic pattern:

```java
public class ExampleComponent implements Component {

}
````

The component should contain:

* fields,
* constructors if needed,
* getters/setters if required.

Avoid:

* rendering code,
* system calls,
* event dispatching,
* game loop logic.

---

# Step 3 - Add To Entity Creation

Entities are normally created through:

```
EntityFactory
```

or:

```
EntityTemplate
```

Do not manually attach components throughout gameplay code.

Example flow:

```
Prefab

   |

   v

EntityTemplate

   |

   v

EntityFactory

   |

   v

Entity + Components
```

---

# Step 4 - Create Or Update System

A component usually exists because some system processes it.

Example:

```
HealthComponent

        |

        v

DamageSystem
```

```
VelocityComponent

        |

        v

MovementSystem
```

```
ProjectileComponent

        |

        v

ProjectileSystem
```

If a component has no consumer, reconsider whether it is needed.

---

# Step 5 - Component Interaction

Components should not communicate directly.

Avoid:

```java
healthComponent.weaponComponent.damage();
```

Prefer:

```
Component

        |

        v

System

        |

        v

Event / Component update
```

---

# Step 6 - Configuration Support

If component data should be configurable:

Update:

```
docs/schemas/
```

Possible schemas:

```
entity.schema.json

weapon.schema.json

projectile.schema.json

character.schema.json
```

Then update:

* configuration model,
* loader,
* prefab data.

---

# Step 7 - Testing

Add tests when component contains non-trivial behaviour or validation.

Location:

```
src/test/java/pl/shooter/engine/
```

Existing areas:

```
ecs/

ecs/components/

ecs/systems/
```

Test:

* initialization,
* state changes,
* interaction with systems.

---

# Example: Adding StaminaComponent

Requirement:

Player needs stamina.

---

Create:

```
StaminaComponent
```

Containing:

```
currentStamina

maximumStamina

regenerationRate
```

---

Create:

```
StaminaSystem
```

Responsible for:

```
regeneration

consumption

limits
```

---

Attach:

```
PLAYER_soldier prefab
```

---

Update:

```
HUD

↓

stamina bar
```

---

# When To Create A System Instead

Do not create a component for behaviour.

Bad:

```
AttackComponent

with:

attack()
calculateDamage()
spawnProjectile()
```

Better:

```
AttackComponent

stores:

attack parameters


CombatSystem

handles:

attack execution
```

---

# Common Mistakes

## Components Containing Logic

Bad:

```java
component.update();
```

Components are data containers.

---

## Creating Components For Temporary State

Avoid:

```
EnemyCurrentlyThinkingComponent
```

unless it represents persistent entity state.

---

## Duplicating Existing Data

Before creating:

```
NewHealthComponent
```

check:

```
HealthComponent
```

---

## Missing System Consumer

Every component should have a clear purpose.

Ask:

```
Which system uses this component?
```

---

# Rules For Claude

When adding a component:

DO:

* keep components data-oriented,
* reuse existing components,
* create systems for behaviour,
* update schemas if required,
* add tests when appropriate.

DO NOT:

* put gameplay logic inside components,
* create duplicate components,
* access systems from components,
* bypass EntityFactory,
* create components without consumers.
