# ECS Architecture

## Purpose

This document describes the Entity Component System architecture used by JGDX-Shooter-Engine.

The engine uses ECS as the main gameplay architecture.

Core principle:

```

Entity = identity

Component = data

System = behaviour

```

---

# ECS Package

Location:

```

pl.shooter.engine.ecs

```

Main classes:

```

Entity

Component

EntityManager

EntityFactory

EntityTemplate

GameSystem

```

---

# Entity

Location:

```

pl.shooter.engine.ecs.Entity

```

An Entity represents a game object identity.

Examples:

```

Player

Enemy

Weapon

Projectile

Pickup

Door

```

Entities do not contain gameplay logic.

They are containers for components.

Example:

```

Entity

|

+-- TransformComponent

+-- HealthComponent

+-- WeaponComponent

+-- RendererComponent

```

---

# Component

Location:

```

pl.shooter.engine.ecs.components

```

Components contain data.

Examples:

```

TransformComponent

HealthComponent

WeaponComponent

AIComponent

ColliderComponent

TextureComponent

````

---

# Component Rules

Components should:

- contain state,
- expose data,
- be simple,
- be reusable.

Components should NOT:

- execute gameplay logic,
- update themselves,
- call systems,
- control other entities.

Bad:

```java
health.takeDamage();
````

Preferred:

```
DamageSystem

        |

        v

HealthComponent
```

---

# EntityManager

Responsible for:

- storing entities,
- creating entities,
- removing entities,
- querying entities.

Systems obtain entities through EntityManager.

---

# EntityFactory

Location:

```
pl.shooter.engine.ecs.EntityFactory
```

Primary entity creation mechanism.

Preferred flow:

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
```

Avoid:

```java
new Entity()
```

inside gameplay systems.

---

# EntityTemplate

Represents reusable entity definitions.

Usually created from:

```
assets/entities/prefabs/
```

Examples:

```
PLAYER_soldier

ENEMY_zombie_runner

WEAPON_railgun_std
```

Templates define:

- components,
- initial values,
- asset references.

---

# GameSystem

Location:

```
pl.shooter.engine.ecs.GameSystem
```

Systems implement gameplay behaviour.

Examples:

```
MovementSystem

CombatSystem

AISystem

RenderSystem

CollisionSystem
```

---

# System Responsibilities

A system should:

- process matching entities,
- modify components,
- communicate through events.

Example:

```
MovementSystem

reads:

TransformComponent

VelocityComponent


updates:

TransformComponent
```

---

# System Execution

Typical runtime flow:

```
InputSystem

        |

        v

IntentComponent

        |

        v

MovementSystem

        |

        v

TransformComponent

        |

        v

RenderSystem
```

---

# Combat Flow Example

Example shooting:

```
Player Input

        |

        v

InputSystem

        |

        v

ShootEvent

        |

        v

CombatSystem

        |

        v

Projectile Entity

        |

        v

ProjectileSystem

        |

        v

DamageSystem
```

---

# AI Flow Example

AI architecture:

```
AIComponent

        |

        v

AISystem

        |

        v

DecisionSystem

        |

        v

BehaviorTreeSystem

        |

        v

Movement / Combat
```

Related packages:

```
pl.shooter.engine.ai

pl.shooter.engine.ecs.components.ai
```

---

# Component Composition

Entities are created by combining components.

Example enemy:

```
Enemy Entity

+ TransformComponent

+ HealthComponent

+ AIComponent

+ ColliderComponent

+ RendererComponent

+ WeaponComponent
```

Different entities reuse the same components.

---

# Existing ECS Areas

## Combat

Components:

```
AttackComponent

WeaponComponent

ProjectileComponent

DamageRequest
```

Systems:

```
CombatSystem

ProjectileSystem

DamageSystem
```

---

## Movement

Components:

```
TransformComponent

VelocityComponent

SteeringComponent
```

Systems:

```
MovementSystem

SteeringSystem

PathfindingSystem
```

---

## AI

Components:

```
AIComponent

BehaviorTreeComponent

DecisionComponent
```

Systems:

```
AISystem

BehaviorTreeSystem

DecisionSystem
```

---

## Rendering

Components:

```
RendererComponent

TextureComponent

AnimationComponent
```

Systems:

```
RenderSystem

AnimationSystem
```

---

## Audio

Components:

```
SoundComponent

AmbientSoundComponent
```

Systems:

```
SoundSystem

AmbientSoundSystem
```

---

# Events Integration

Systems should communicate indirectly when possible.

Example:

```
CombatSystem

        |

        v

ShootEvent

        |

        v

SoundSystem
```

or:

```
DamageSystem

        |

        v

DeathEvent

        |

        v

ScoreSystem
```

---

# Adding New Gameplay Feature

Before creating classes:

Check:

1. Existing components.
2. Existing systems.
3. Existing events.
4. Existing configuration.
5. Existing prefabs.

Prefer:

```
new Component

+

existing System
```

over:

```
new Manager class
```

---

# Common Mistakes

Avoid:

## God Components

Bad:

```
PlayerComponent
```

containing:

- movement,
- inventory,
- weapons,
- health,
- rendering.

Prefer:

```
PlayerComponent

+

InventoryComponent

+

WeaponComponent

+

HealthComponent
```

---

## Logic In Components

Bad:

```java
weapon.fire();
```

Preferred:

```
CombatSystem

        |

        v

WeaponComponent
```

---

## Direct System Coupling

Avoid:

```
CombatSystem

calls

SoundSystem
```

Prefer:

```
EventBus
```

---

# Rules For Claude

When adding ECS code:

DO:

- reuse existing components,
- reuse existing systems,
- follow composition,
- use EntityFactory,
- use events.

DO NOT:

- add gameplay logic to components,
- create unnecessary managers,
- bypass ECS,
- directly manipulate unrelated systems,
- create duplicate functionality.
