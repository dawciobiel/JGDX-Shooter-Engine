# Combat System Architecture

## Purpose

This document describes the combat architecture used by JGDX-Shooter-Engine.

The combat system is based on ECS and data-driven configuration.

Main principle:

```

Weapons provide configuration.

Entities provide state.

Systems execute combat behaviour.

```

Combat logic must not be placed inside weapon or projectile classes.

---

# Combat Related Packages

Main ECS location:

```

src/main/java/pl/shooter/engine/ecs/

```

Important components:

```

WeaponComponent

WeaponStats

ProjectileComponent

DamageRequest

AttackComponent

ActiveWeaponState

AmmoPickupComponent

```

Important systems:

```

CombatSystem

ProjectileSystem

DamageSystem

DetonationSystem

```

---

# Combat Architecture Overview

Runtime flow:

```

Input

|

v

CombatSystem

|

v

Weapon state

|

v

Projectile creation

|

v

ProjectileSystem

|

v

Collision

|

v

DamageSystem

|

v

Effects

```

---

# Weapon Architecture

Weapons are ECS entities.

Example:

```

WEAPON_railgun_std

```

    |

    v

```

Entity

```

    |

    v

```

Components

````

A weapon should not be represented by:

```java
class Railgun extends Weapon
````

Use ECS composition.

---

# Weapon Components

## WeaponComponent

Stores weapon identity and references.

Possible data:

* weapon type,
* configuration reference,
* owner,
* state.

---

## WeaponStats

Stores weapon parameters.

Examples:

* damage,
* fire rate,
* range,
* spread,
* projectile type.

Weapon values should come from configuration.

Avoid:

```java
damage = 100;
```

inside systems.

---

## ActiveWeaponState

Tracks currently equipped weapon state.

Examples:

* selected weapon,
* cooldown,
* reload state.

---

# Weapon Configuration

Location:

```
assets/entities/prefabs/
```

Examples:

```
WEAPON_railgun_std

WEAPON_flamethrower

WEAPON_glock_17
```

Related schema:

```
docs/schemas/weapon.schema.json
```

Configuration defines:

* statistics,
* visuals,
* sounds,
* projectile references.

---

# Ammo Architecture

Ammo is data-driven.

Related component:

```
AmmoPickupComponent
```

Ammo configuration:

```
docs/schemas/ammo.schema.json
```

Contains:

* ammo type,
* amount,
* pickup behaviour.

---

# Projectile Architecture

Projectiles are ECS entities.

Examples:

```
PROJECTILE_bullet_std

PROJECTILE_rocket_std

PROJECTILE_flame

PROJECTILE_grenade_std
```

Created through:

```
EntityFactory
```

---

# Projectile Components

## ProjectileComponent

Stores projectile data.

Examples:

* velocity,
* owner,
* damage information,
* lifetime.

---

# Projectile Flow

Example:

```
Weapon

 |

 v

Projectile Entity

 |

 v

ProjectileSystem

 |

 v

Collision

 |

 v

DamageRequest

 |

 v

DamageSystem
```

---

# CombatSystem

Responsible for:

* processing attack requests,
* weapon cooldowns,
* creating projectiles,
* handling fire modes.

It should not:

* apply damage directly,
* play sounds directly,
* render effects.

---

# ProjectileSystem

Responsible for:

* projectile movement,
* lifetime,
* collision interaction.

It should not:

* decide damage rules.

---

# DamageSystem

Responsible for:

* applying damage,
* health changes,
* death handling.

Flow:

```
DamageRequest

        |

        v

DamageSystem

        |

        v

HealthComponent update
```

---

# DamageRequest

Damage should be transferred as data.

Example:

```
Attacker

Damage amount

Damage type

Target
```

Avoid direct calls:

```java
target.takeDamage(amount);
```

---

# Events

Combat uses EventBus.

Examples:

```
ShootEvent

BulletFiredEvent

ReloadEvent

EmptyWeaponEvent

DeathEvent
```

Preferred:

```
CombatSystem

        |

        v

ShootEvent

        |

        v

Audio / Effects / UI
```

---

# Weapon Effects

Visual and audio effects should be separated.

Examples:

* muzzle flash,
* sound,
* particles,
* camera shake.

Communication:

```
Combat event

        |

        v

Effect systems
```

---

# Explosion And Detonation

System:

```
DetonationSystem
```

Handles:

* explosive effects,
* area damage,
* secondary effects.

Do not place explosion logic inside projectile objects.

---

# Collision And Combat

Collision detects interaction.

Combat decides consequences.

Example:

```
CollisionSystem

        |

        v

Projectile hit

        |

        v

DamageRequest

        |

        v

DamageSystem
```

---

# Adding New Weapon

Workflow:

## Step 1

Create configuration.

Example:

```
weapon.schema compatible file
```

---

## Step 2

Create prefab.

Location:

```
assets/entities/prefabs/
```

---

## Step 3

Add required components.

---

## Step 4

Connect projectile if needed.

---

## Step 5

Add tests.

---

# Adding New Projectile

Workflow:

1. Create projectile configuration.

2. Create prefab.

3. Add projectile components.

4. Verify collision behaviour.

5. Verify damage processing.

---

# Combat Testing

Test:

* weapon creation,
* ammo handling,
* projectile spawning,
* collision,
* damage application,
* death events.

Avoid tests depending on graphics.

---

# Common Mistakes

## Weapon Classes

Bad:

```java
class Shotgun extends Weapon
```

Better:

```
WeaponComponent

+

WeaponStats

+

CombatSystem
```

---

## Direct Damage Calls

Bad:

```java
enemy.damage(50);
```

Better:

```
DamageRequest

+

DamageSystem
```

---

## Hardcoded Weapons

Bad:

```java
if(type == "railgun")
        {
damage = 500;
        }
```

Better:

```
weapon configuration
```

---

## Mixing Audio With Combat

Bad:

```java
weapon.fire();

sound.play();
```

Better:

```
ShootEvent

+

SoundSystem
```

---

# Rules For Claude

When modifying combat:

DO:

* use ECS entities,
* use WeaponComponent,
* use ProjectileComponent,
* use DamageSystem,
* use events,
* use configuration files.

DO NOT:

* create weapon subclasses,
* hardcode weapon statistics,
* apply damage directly,
* bypass EntityFactory,
* mix combat with rendering/audio.
