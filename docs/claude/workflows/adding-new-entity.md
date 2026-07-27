# Adding New Entity Workflow

## Purpose

This document describes the standard process for adding a new game entity to JGDX-Shooter-Engine.

The engine uses:

- ECS architecture,
- data-driven configuration,
- entity prefabs,
- EntityFactory.

New entities should not be created by manually constructing Java objects inside gameplay code.

---

# General Entity Creation Flow

The standard flow:

```

Concept

```

|

v

```

Asset preparation

```

|

v

```

Configuration / Prefab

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

ECS Entity

```

|

v

```

Systems process entity

```

---

# Step 1 - Define Entity Purpose

Before creating files, determine:

- entity category,
- required behaviour,
- required components,
- required assets,
- required systems.

Examples:

Enemy:

```

AI
Health
Movement
Collision
Rendering
Combat

```

Weapon:

```

Weapon
Renderer
Sound
Animation

```

Pickup:

```

Collider
Interaction
Inventory effect
Renderer

```

---

# Step 2 - Check Existing Components

Before creating a new component:

Check:

```

pl.shooter.engine.ecs.components

```

Existing components may already provide required functionality.

Examples:

```

HealthComponent

TransformComponent

WeaponComponent

ColliderComponent

RendererComponent

```

Prefer reusing existing components.

---

# Step 3 - Create Assets

Place assets according to:

```

docs/claude/architecture/asset-pipeline.md

```

Common locations:

Textures:

```

assets/data/textures/

```

Audio:

```

assets/audio/

```

Entity definitions:

```

assets/entities/

```

---

# Step 4 - Create Prefab

Location:

```

assets/entities/prefabs/

```

Naming convention:

```

TYPE_name

```

Examples:

```

ENEMY_zombie_runner

WEAPON_railgun_std

PICKUP_energy_std

PROJECTILE_rocket_std

```

Prefab should describe:

- components,
- initial values,
- asset references.

---

# Step 5 - Configuration Schema

If the entity introduces new configurable data:

Update:

```

docs/schemas/

```

Example:

```

weapon.schema.json

entity.schema.json

projectile.schema.json

```

Schema changes should happen before runtime implementation.

---

# Step 6 - Java Implementation

Use existing architecture:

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

Entity

````

Do not create:

```java
new Entity();
````

inside systems.

---

# Step 7 - Add Required Systems

Determine which systems process the entity.

Examples:

Enemy:

```
AISystem

MovementSystem

CombatSystem

CollisionSystem

RenderSystem
```

Projectile:

```
ProjectileSystem

CollisionSystem

DamageSystem

RenderSystem
```

---

# Step 8 - Add Events If Needed

If the entity communicates with other systems:

Use:

```
pl.shooter.engine.events
```

Examples:

Enemy death:

```
DeathEvent
```

Weapon firing:

```
ShootEvent
```

Interaction:

```
InteractionEvent
```

Avoid direct system dependencies.

---

# Step 9 - Add Test Content

Before adding the entity to production maps:

Create a test environment.

Possible location:

```
assets/world/maps/
```

Examples:

```
spawning_test

rocket_test

flamethrower_test
```

---

# Step 10 - Documentation

If the entity introduces new mechanics:

Update:

```
docs/
```

Possible documents:

```
system-broni.md

documentation-ecs.md

game-objects-creation.md
```

---

# Example: Adding Enemy

Example flow:

```
New zombie type

        |

        v

Create textures

assets/data/textures/entities/enemies/

        |

        v

Create prefab

assets/entities/prefabs/ENEMY_zombie_new

        |

        v

Add components

HealthComponent

AIComponent

ColliderComponent

RendererComponent

        |

        v

Configure AI

        |

        v

Test in map

spawning_test
```

---

# Common Mistakes

Avoid:

## Creating Entity Directly

Bad:

```java
Entity enemy = new Entity();
```

---

## Creating Duplicate Components

Bad:

```
EnemyHealthComponent
```

when:

```
HealthComponent
```

already exists.

---

## Hardcoding Values

Bad:

```java
speed = 3.5f;
damage = 50;
```

Prefer configuration.

---

## Creating Manager Classes

Avoid:

```
EnemyManager
WeaponManager
PickupManager
```

unless there is a strong architectural reason.

Prefer:

```
Component + System
```

---

# Rules For Claude

When adding an entity:

DO:

- inspect existing prefabs,
- reuse ECS components,
- use EntityFactory,
- follow asset structure,
- update documentation.

DO NOT:

- bypass ECS,
- create manual entity construction,
- hardcode gameplay values,
- duplicate existing functionality,
- create unnecessary managers.
