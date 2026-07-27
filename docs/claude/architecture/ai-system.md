# AI System Architecture

## Purpose

This document describes the artificial intelligence architecture used by JGDX-Shooter-Engine.

The engine uses a layered AI architecture based on:

- ECS components,
- behaviour trees,
- decision systems,
- pathfinding,
- steering behaviours.

Main principle:

```

AI components store state and parameters.

AI systems execute behaviour.

```

Do not implement enemy intelligence directly inside entity classes.

---

# AI Package Structure

Main location:

```

src/main/java/pl/shooter/engine/ai/

```

Structure:

```

ai/

├── btree
└── pathfinding

```

Related ECS components:

```

engine/ecs/components/ai/

```

---

# AI Architecture Overview

Runtime flow:

```

Entity

```

|

v

```

AI Components

```

|

v

```

AI Systems

```

|

v

```

Decision

```

|

v

```

Movement / Combat / Interaction

```

---

# AI Components

Location:

```

src/main/java/pl/shooter/engine/ecs/components/ai/

```

Current components include:

```

AIComponent

BehaviorTreeComponent

DecisionComponent

MeleeTraitComponent

MovementTraitComponent

ShootingTraitComponent

````

---

# AIComponent

Purpose:

Stores general AI state.

Possible data:

- current AI state,
- awareness,
- targets,
- timers.

It should not execute behaviour.

Bad:

```java
ai.attack();
````

Better:

```
AIComponent

+

AISystem
```

---

# BehaviorTreeComponent

Purpose:

Stores behaviour tree information.

The component represents:

- active tree,
- execution state,
- tree context.

Behaviour execution belongs to:

```
BehaviorTreeSystem
```

---

# DecisionComponent

Purpose:

Stores decision-related state.

Used by:

```
DecisionSystem
```

Examples:

- selected action,
- decision cooldown,
- evaluation state.

---

# AI Traits

AI capabilities are represented by components.

Examples:

```
MovementTraitComponent

ShootingTraitComponent

MeleeTraitComponent
```

This allows composition.

Example:

Zombie:

```
Entity

+

AIComponent

+

MovementTraitComponent

+

MeleeTraitComponent
```

Sniper:

```
Entity

+

AIComponent

+

MovementTraitComponent

+

ShootingTraitComponent
```

---

# AI Systems

## AISystem

Responsible for:

- general AI processing,
- updating AI entities,
- coordinating AI state.

Should not contain:

- rendering,
- physics,
- direct weapon implementation.

---

## BehaviorTreeSystem

Responsible for:

- behaviour tree execution,
- node evaluation,
- behaviour transitions.

Flow:

```
BehaviorTreeComponent

        |

        v

BehaviorTreeSystem

        |

        v

Action result
```

---

## DecisionSystem

Responsible for:

- choosing actions,
- evaluating conditions,
- updating decisions.

Example:

```
Can attack?

        |

        v

Select attack behaviour
```

---

## PathfindingSystem

Responsible for:

- calculating paths,
- navigation requests,
- path updates.

Related data:

```
assets/world/maps/*/nav/
```

---

## SteeringSystem

Responsible for:

- movement steering,
- direction correction,
- target following.

---

## LocalAvoidanceSystem

Responsible for:

- avoiding nearby entities,
- preventing movement conflicts.

---

# Behaviour Tree Architecture

General flow:

```
Root Node

    |

    +-- Conditions

    |

    +-- Actions

    |

    +-- Results
```

Example:

```
EnemyBehaviour

    |

    +-- IsPlayerVisible?

            |

            +-- Attack

            |

            +-- Search
```

---

# AI Decision Flow

Example enemy:

```
AISystem

    |

    v

DecisionSystem

    |

    v

BehaviorTreeSystem

    |

    v

Movement / Combat systems
```

---

# AI And ECS

AI is implemented through composition.

Example:

Enemy entity:

```
Entity

Components:

TransformComponent

HealthComponent

AIComponent

BehaviorTreeComponent

MovementTraitComponent

RendererComponent
```

The entity itself contains no AI logic.

---

# AI And Combat

AI should not directly control weapons.

Bad:

```java
enemy.weapon.fire();
```

Better:

```
AI decision

        |

        v

ShootEvent

        |

        v

Combat / Weapon systems
```

---

# AI And Navigation

Navigation flow:

```
AI

 |

 v

PathfindingSystem

 |

 v

Path result

 |

 v

SteeringSystem

 |

 v

MovementSystem
```

---

# AI States

State should be represented by data.

Examples:

```
IDLE

PATROL

CHASE

ATTACK

SEARCH

FLEE
```

Avoid:

```java
class ZombieAttackState
```

unless it is part of existing architecture.

---

# Adding New AI Behaviour

Workflow:

## Step 1

Check existing systems.

```
AISystem

BehaviorTreeSystem

DecisionSystem
```

---

## Step 2

Create or extend component data.

---

## Step 3

Add behaviour tree logic.

---

## Step 4

Connect action to existing systems.

---

## Step 5

Add tests.

---

# AI Testing

Test:

- decision selection,
- behaviour transitions,
- pathfinding,
- movement response.

Avoid tests depending on rendering.

---

# Performance Rules

AI updates should not unnecessarily run every frame.

Consider:

- update intervals,
- distance checks,
- activation ranges.

---

# Common Mistakes

## Hardcoded Enemy Logic

Bad:

```java
if(playerVisible)
{
    shoot();
}
```

Better:

```
DecisionSystem

+

BehaviorTreeSystem
```

---

## AI Inside Entity

Bad:

```java
ZombieEntity.updateAI()
```

Use ECS.

---

## AI Directly Controlling Systems

Bad:

```
AI

|

v

WeaponSystem.fire()
```

Better:

```
AI

|

v

Event
```

---

## One Huge AI System

Avoid:

```
AISystem

handles:

navigation

combat

shooting

melee

animations
```

Keep responsibilities separated.

---

# Rules For Claude

When modifying AI:

DO:

- use AI components,
- use behavior trees,
- use DecisionSystem,
- use PathfindingSystem,
- communicate through events,
- keep AI data-driven.

DO NOT:

- create enemy subclasses,
- put AI logic in entities,
- hardcode behaviours,
- bypass ECS,
- directly call unrelated systems.
