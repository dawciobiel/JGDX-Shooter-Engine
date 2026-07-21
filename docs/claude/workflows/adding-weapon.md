# Adding A New Weapon Workflow

## Purpose

Weapons in JGDX-Shooter-Engine are data-driven objects.

A new weapon should normally be created through:

```

configuration

```
    |

    v
```

weapon definition

```
    |

    v
```

weapon prefab

```
    |

    v
```

WeaponComponent

```
    |

    v
```

systems process behaviour

```

Do not implement every weapon as a separate Java class.

---

# Before Adding A Weapon

Check existing weapons:

```

assets/entities/prefabs/

```

Examples:

```

WEAPON_glock_17

WEAPON_flamethrower

WEAPON_lightning_gun

WEAPON_railgun_std

WEAPON_mossberg_500

```

Find the closest existing weapon and reuse its structure.

---

# Weapon Architecture

Main ECS components:

```

WeaponComponent
WeaponStats
ActiveWeaponState

```

Additional components depend on behaviour:

Projectile based weapon:

```

WeaponComponent

*

ProjectileComponent

```

Flamethrower:

```

WeaponComponent

*

BurningComponent

```

Energy weapon:

```

WeaponComponent

*

special projectile/effect components

```

---

# Weapon Creation Steps

## 1. Define Weapon Data

Add or update weapon configuration.

Check:

```

docs/schemas/weapon.schema.json

```

Configuration should contain:

- damage,
- fire rate,
- ammunition,
- projectile type,
- reload parameters,
- sounds,
- visual properties.

Avoid hardcoded values in Java.

---

## 2. Create Weapon Prefab

Create:

```

assets/entities/prefabs/WEAPON_name

```

Follow naming convention:

```

WEAPON_<name>

```

Examples:

```

WEAPON_railgun_std

WEAPON_flamethrower

```

---

## 3. Add Required Components

Typical weapon:

```

WeaponComponent

WeaponStats

RendererComponent

SoundComponent

```

Additional components:

```

ProjectileComponent

ParticleComponent

LightComponent

AnimationComponent

```

Only add components required by the weapon.

---

# Projectile Weapons

Projectile lifecycle:

```

Weapon

fires

ShootEvent

```
    |

    v
```

Projectile entity created

```
    |

    v
```

ProjectileSystem

```
    |

    v
```

Collision / Damage

```
    |

    v
```

Impact event

```

Projectile configuration belongs to projectile objects, not weapons.

---

# Weapon Systems

Relevant systems:

```

CombatSystem

ProjectileSystem

SoundSystem

AnimationSystem

ParticleUpdateSystem

```

A new weapon should usually integrate with existing systems.

Avoid creating:

```

LaserWeaponSystem

RocketWeaponSystem

FireWeaponSystem

```

unless the behaviour cannot be represented by existing architecture.

---

# Adding Unique Weapon Behaviour

Before creating new code:

Check:

1. Existing components.
2. Existing systems.
3. Existing events.

Preferred extension order:

```

new configuration

```
    |
```

new component

```
    |
```

existing system extension

```
    |
```

new system only if required

```

---

# Sounds And Visual Assets

Weapon assets belong in:

```

assets/data/textures/weapons/

assets/audio/entities/weapons/

```

Examples:

```

assets/data/textures/weapons/railgun

assets/audio/entities/weapons/flamethrower

```

Do not load assets directly from weapon code.

Use existing asset management.

---

# Testing A New Weapon

Verify:

## Configuration

- schema validation,
- correct values,
- no missing fields.

## Prefab

- correct components,
- correct naming.

## Runtime

Check:

- spawning,
- shooting,
- ammunition,
- reload,
- effects,
- sounds,
- damage,
- collision.

---

# Debugging Weapon Problems

Check:

```

WeaponComponent

WeaponStats

CombatSystem

ProjectileSystem

EventBus

```

Common problems:

- missing component,
- wrong prefab path,
- missing projectile definition,
- missing asset,
- incorrect event flow.

---

# Rules For Claude

When adding weapons:

DO:

- use existing weapon architecture,
- create prefab,
- use configuration,
- reuse CombatSystem,
- reuse ProjectileSystem,
- use events for communication.

DO NOT:

- create one Java class per weapon,
- hardcode damage values,
- bypass ECS,
- create direct dependencies between systems,
- duplicate existing weapon logic.
