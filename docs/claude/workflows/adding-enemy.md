# Adding New Enemy Workflow

## Purpose

This document describes the standard process for adding a new enemy type to JGDX-Shooter-Engine.

Enemies are implemented using:

- ECS architecture,
- entity prefabs,
- AI components,
- behavior trees,
- configuration-driven parameters.

A new enemy should be created by composing existing engine features.

---

# Enemy Creation Flow

General workflow:

```

Enemy concept

```
    |

    v
```

Assets preparation

```
    |

    v
```

Enemy prefab

```
    |

    v
```

ECS components

```
    |

    v
```

AI configuration

```
    |

    v
```

Behavior implementation

```
    |

    v
```

Test map

```
    |

    v
```

Gameplay validation

```

---

# Step 1 - Define Enemy Behaviour

Before implementation define:

- role,
- movement type,
- attack style,
- defensive behaviour,
- special abilities.

Examples:

```

Melee enemy

Ranged enemy

Fast attacker

Heavy enemy

Support enemy

Boss enemy

```

---

# Step 2 - Check Existing ECS Components

Before creating new components check:

```

pl.shooter.engine.ecs.components

```

Existing reusable components:

```

HealthComponent

AIComponent

BehaviorTreeComponent

DecisionComponent

MovementTraitComponent

ShootingTraitComponent

MeleeTraitComponent

ColliderComponent

RendererComponent

AnimationComponent

```

Prefer composition over creating specialized classes.

---

# Step 3 - Create Enemy Assets

Follow:

```

docs/claude/architecture/asset-pipeline.md

```

---

## Textures

Location:

```

assets/data/textures/entities/enemies/

```

Examples:

```

enemies/zombie/

enemies/spider/

```

---

## Audio

Location:

```

assets/audio/entities/enemies/

```

Examples:

```

enemies/zombie/

enemies/spider/

```

Possible sounds:

- idle,
- attack,
- hurt,
- death,
- movement.

---

# Step 4 - Create Enemy Prefab

Location:

```

assets/entities/prefabs/

```

Naming:

```

ENEMY_name

```

Examples:

```

ENEMY_zombie_runner

ENEMY_zombie_marksman_std

ENEMY_spider_robot

```

Prefab defines:

- components,
- initial values,
- asset references,
- AI configuration.

---

# Step 5 - Select Components

Typical enemy:

```

TransformComponent

HealthComponent

AIComponent

ColliderComponent

RendererComponent

AnimationComponent

```

Additional:

```

WeaponComponent

ShootingTraitComponent

MeleeTraitComponent

SteeringComponent

BehaviorTreeComponent

```

---

# Step 6 - Configure AI

AI package:

```

pl.shooter.engine.ai

```

Related ECS:

```

pl.shooter.engine.ecs.components.ai

```

AI flow:

```

AIComponent

```
    |

    v
```

AISystem

```
    |

    v
```

DecisionSystem

```
    |

    v
```

BehaviorTreeSystem

```
    |

    v
```

Action execution

```

---

# Step 7 - Behavior Tree

Location:

```

pl.shooter.engine.ai.btree

```

Existing structure:

```

btree/

├── actions/
└── conditions/

```

Behavior tree should describe decisions.

Example:

```

Enemy detected player?

```
    |

    +-- No
    |
    +--> Patrol


    |

    +-- Yes
         |
         +--> Attack
         |
         +--> Chase
```

```

---

# Step 8 - Movement

Depending on enemy type:

Simple movement:

```

MovementSystem

```

Advanced:

```

SteeringSystem

PathfindingSystem

```

Components:

```

VelocityComponent

SteeringComponent

```

---

# Step 9 - Combat

Melee enemy:

```

MeleeTraitComponent

AttackComponent

CombatSystem

```

Ranged enemy:

```

ShootingTraitComponent

WeaponComponent

CombatSystem

```

Projectile based attacks:

```

ProjectileComponent

ProjectileSystem

```

---

# Step 10 - Spawning

Enemy spawning uses:

```

SpawningSystem

```

Related assets:

```

assets/world/maps/

```

Test maps may include:

```

spawning_test

dodger_test

```

---

# Step 11 - Events

Enemy behaviour may use events:

Examples:

Death:

```

DeathEvent

```

Attack:

```

ShootEvent

InteractionEvent

```

Audio:

```

TauntEvent

IdleSoundEvent

```

Avoid direct system calls.

---

# Example: Adding Fast Zombie

Flow:

```

Create textures

```
    |

    v
```

assets/data/textures/entities/enemies/zombie

Create sounds

```
    |

    v
```

assets/audio/entities/enemies/zombie

Create prefab

```
    |

    v
```

ENEMY_zombie_runner

Add components:

HealthComponent

AIComponent

BehaviorTreeComponent

MovementTraitComponent

Create behaviour:

Chase player

Attack when close

Test:

spawning_test

```

---

# Testing Enemy

Before adding to normal gameplay verify:

## Movement

- navigation,
- collision,
- speed.

## AI

- detection,
- decisions,
- state transitions.

## Combat

- attacks,
- damage,
- death.

## Presentation

- animation,
- sounds,
- effects.

---

# Common Mistakes

## Creating Enemy Manager

Avoid:

```

ZombieManager
EnemyManager

```

Prefer:

```

Entity

*

Components

*

Systems

```

---

## Putting AI Logic In Component

Bad:

```

AIComponent.attack()

```

Good:

```

AISystem

BehaviorTreeSystem

DecisionSystem

````

---

## Hardcoding Enemy Stats

Bad:

```java
health = 500;
speed = 4;
````

Good:

```
configuration

        |

        v

Component values
```

---

## Creating Duplicate AI Systems

Before adding:

```
NewEnemyAISystem
```

check:

```
AISystem

DecisionSystem

BehaviorTreeSystem
```

---

# Rules For Claude

When adding an enemy:

DO:

* reuse ECS components,
* use existing AI systems,
* create prefab,
* configure behaviour,
* test on a map,
* update documentation.

DO NOT:

* create enemy managers,
* hardcode statistics,
* put AI logic into components,
* bypass Behavior Trees,
* duplicate existing AI functionality.
