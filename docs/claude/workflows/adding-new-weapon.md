# Adding New Weapon Workflow

## Purpose

This document describes the standard process for adding a new weapon to JGDX-Shooter-Engine.

The weapon system uses:

- ECS architecture,
- configuration-driven design,
- entity prefabs,
- projectile entities,
- event communication.

Weapons should be implemented as data-driven objects.

---

# Weapon Creation Flow

General workflow:

```

Weapon concept

```

    |

    v

```

Weapon configuration

```

    |

    v

```

Weapon schema validation

```

    |

    v

```

Weapon prefab

```

    |

    v

```

Weapon components

```

    |

    v

```

Projectile configuration

```

    |

    v

```

Runtime systems

```

---

# Step 1 - Define Weapon Type

Before implementation define:

- weapon category,
- firing behaviour,
- ammunition type,
- projectile type,
- required effects.

Examples:

```

Hitscan weapon

Projectile weapon

Area damage weapon

Continuous weapon

Melee weapon

```

---

# Step 2 - Check Existing Components

Before creating new classes check:

```

pl.shooter.engine.ecs.components

```

Existing weapon-related components:

```

WeaponComponent

WeaponMountComponent

WeaponStats

ProjectileComponent

AmmoPickupComponent

ActiveWeaponState

```

Reuse existing components whenever possible.

---

# Step 3 - Weapon Assets

Follow:

```

docs/claude/architecture/asset-pipeline.md

```

---

## Textures

Location:

```

assets/data/textures/weapons/

```

Examples:

```

pistol/

shotgun/

railgun/

rocket_launcher/

```

---

## Audio

Location:

```

assets/audio/entities/weapons/

```

Examples:

```

weapons/flamethrower/

weapons/lightning_gun/

weapons/railgun_std/

```

---

# Step 4 - Weapon Configuration

Weapon configuration belongs to:

```

assets/data/configs/

```

or entity prefab data.

Typical configurable values:

- damage,
- fire rate,
- ammo usage,
- reload time,
- projectile type,
- spread,
- range,
- effects.

Do not hardcode these values in Java.

---

# Step 5 - Validate Schema

Weapon data should match:

```

docs/schemas/weapon.schema.json

```

Projectile data:

```

docs/schemas/projectile.schema.json

```

Before adding new fields:

1. update schema,
2. update configuration model,
3. update loader.

---

# Step 6 - Create Weapon Prefab

Location:

```

assets/entities/prefabs/

```

Naming:

```

WEAPON_name

```

Examples:

```

WEAPON_glock_17

WEAPON_railgun_std

WEAPON_flamethrower

```

Prefab defines:

- weapon components,
- textures,
- sounds,
- statistics,
- projectile reference.

---

# Step 7 - Projectile Definition

Projectile weapons usually create projectile entities.

Flow:

```

Weapon

```

|

v

```

ShootEvent

```

|

v

```

Projectile Entity

```

|

v

```

ProjectileSystem

```

|

v

```

DamageSystem

```

Projectile prefab examples:

```

PROJECTILE_bullet_std

PROJECTILE_rocket_std

PROJECTILE_flame

PROJECTILE_plasma_bolt_violet

```

---

# Step 8 - Required Components

Typical weapon entity:

```

WeaponComponent

WeaponStats

RendererComponent

TextureComponent

SoundComponent

```

Projectile entity:

```

ProjectileComponent

TransformComponent

VelocityComponent

ColliderComponent

Damage data

```

---

# Step 9 - System Integration

Weapon behaviour is handled by systems.

Relevant systems:

```

CombatSystem

ProjectileSystem

CollisionSystem

DamageSystem

SoundSystem

AnimationSystem

```

Avoid adding firing logic directly into:

```

WeaponComponent

```

---

# Step 10 - Events

Weapons communicate through events.

Examples:

Shooting:

```

ShootEvent

```

Reloading:

```

ReloadEvent

```

Empty magazine:

```

EmptyWeaponEvent

```

Bullet creation:

```

BulletFiredEvent

```

---

# Example Weapon Flow

Example: new plasma rifle.

```

Create textures

```

    |

    v

```

assets/data/textures/weapons/plasma_rifle

Create audio

```

    |

    v

```

assets/audio/entities/weapons/plasma_rifle

Create projectile

```

    |

    v

```

PROJECTILE_plasma_bolt

Create weapon prefab

```

    |

    v

```

WEAPON_plasma_rifle

Configure stats

```

    |

    v

```

WeaponSystem usage

Test map

```

    |

    v

```

rocket_test / custom test map

```

---

# Continuous Weapons

Weapons like:

- flamethrower,
- lightning gun,

may require:

- sustained sound events,
- particle systems,
- continuous damage,
- beam/flame entities.

Related:

```

SustainedSoundEvent

ParticleComponent

ProjectileSystem

````

---

# Weapon Testing

Before using in normal gameplay:

Create a test scenario.

Check:

- firing,
- reload,
- ammo consumption,
- sounds,
- particles,
- collision,
- damage,
- destruction effects.

---

# Common Mistakes

## Hardcoded Statistics

Bad:

```java
damage = 100;
````

Good:

```
weapon configuration

        |

        v

WeaponStats
```

---

## Weapon Logic Inside Component

Bad:

```
WeaponComponent.fire()
```

Good:

```
CombatSystem

        |

        v

WeaponComponent
```

---

## Direct System Calls

Avoid:

```
WeaponComponent

calls

SoundSystem
```

Use:

```
EventBus
```

---

## Duplicate Projectile Types

Before creating:

```
PROJECTILE_new
```

check existing projectiles.

Possible reuse:

```
PROJECTILE_bullet_std

PROJECTILE_rocket_std

PROJECTILE_flame
```

---

# Rules For Claude

When adding a weapon:

DO:

- check existing weapon prefabs,
- reuse components,
- update schemas,
- use configuration,
- create test content,
- update documentation.

DO NOT:

- hardcode weapon values,
- bypass ECS,
- put weapon logic into components,
- create unnecessary managers,
- duplicate projectile implementations.
