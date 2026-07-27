# Configuration System Architecture

## Purpose

This document describes the configuration architecture used by JGDX-Shooter-Engine.

The engine follows a data-driven design.

Main principle:

```

Code provides behaviour.

Configuration provides data.

```

New gameplay objects should usually be created through configuration instead of new Java classes.

---

# Configuration Package Structure

Main location:

```

src/main/java/pl/shooter/engine/config/

```

Structure:

```

config/

├── loader
└── models

```

Responsibilities:

- loading configuration files,
- parsing data,
- validating data,
- providing typed models.

---

# Configuration Assets

Main location:

```

assets/data/configs/

```

Contains:

- engine settings,
- gameplay configuration,
- HUD configuration,
- object definitions.

Examples:

```

engine.toml

hud-layout.json

```

---

# Schema Documentation

Schemas are stored in:

```

docs/schemas/

```

Current schemas include:

```

engine_config.schema.json

gameplay_config.schema.json

entity.schema.json

weapon.schema.json

projectile.schema.json

character.schema.json

ammo.schema.json

dialogue.schema.json

```

Schemas define allowed structure.

---

# Configuration Loading Flow

Runtime flow:

```

Configuration File

```

    |

    v

```

Config Loader

```

    |

    v

```

Configuration Model

```

    |

    v

```

Engine Systems

```

---

# Configuration Models

Configuration models represent parsed data.

Examples:

```

engine/config/models/

```

Models should:

- contain configuration data,
- provide validation-friendly structures.

Models should not:

- execute gameplay logic,
- control systems.

---

# TOML Configuration

Used for engine-level settings.

Example:

```

assets/data/configs/engine.toml

```

Suitable for:

- renderer settings,
- audio settings,
- engine parameters.

---

# JSON Configuration

Used for structured objects.

Examples:

```

weapon.json

entity.json

hud-layout.json

```

Suitable for:

- nested objects,
- schemas,
- external tooling.

---

# Entity Configuration

Entity definitions should use:

```

docs/schemas/entity.schema.json

```

and prefabs:

```

assets/entities/prefabs/

```

Example:

```

ENEMY_zombie_runner

PLAYER_soldier

WEAPON_railgun_std

```

---

# Prefab Architecture

Prefabs describe entity composition.

Example:

```

Prefab

|

+-- TransformComponent

+-- HealthComponent

+-- RendererComponent

+-- AIComponent

```

The prefab defines what components exist.

Systems define what components do.

---

# Weapon Configuration

Weapons should use:

```

docs/schemas/weapon.schema.json

````

Configuration contains:

- damage,
- fire rate,
- ammo,
- projectile,
- sounds,
- visual references.

Avoid:

```java
damage = 50;
````

inside Java classes.

---

# Projectile Configuration

Projectiles use:

```
docs/schemas/projectile.schema.json
```

Contains:

- speed,
- lifetime,
- damage,
- collision behaviour,
- visual reference.

---

# Dialogue Configuration

Dialogue uses:

```
docs/schemas/dialogue.schema.json
```

Dialogue data should be external.

Do not hardcode:

```java
"You found a weapon!"
```

inside gameplay code.

---

# Configuration Validation

Before using configuration:

1. Load file.

2. Validate structure.

3. Convert to model.

4. Pass to systems.

Invalid configuration should fail early.

---

# Configuration And ECS

Components should store runtime state.

Configuration provides initial values.

Example:

Configuration:

```
health: 100
```

creates:

```
HealthComponent

currentHealth = 100
maxHealth = 100
```

---

# Configuration And Resources

Configuration should reference resources.

Example:

Good:

```json
{
 "texture": "entities/zombie/default"
}
```

Bad:

```json
{
 "texturePath": "/absolute/path/file.png"
}
```

---

# Adding New Configuration Type

Workflow:

## Step 1

Create schema.

Location:

```
docs/schemas/
```

---

## Step 2

Create configuration model.

Location:

```
engine/config/models/
```

---

## Step 3

Create loader support.

---

## Step 4

Connect with systems.

---

## Step 5

Add validation tests.

---

# Configuration Versioning

Configuration formats may evolve.

Changes should consider:

- backward compatibility,
- migration,
- validation.

---

# Development Rules

Prefer:

```
new object

        |

        v

schema

        |

        v

configuration

        |

        v

prefab
```

over:

```
new Java class

        |

        v

hardcoded behaviour
```

---

# Common Mistakes

## Hardcoded Gameplay Values

Bad:

```java
enemy.speed = 5;
```

Better:

```
enemy.json
```

---

## Configuration Containing Logic

Bad:

```json
{
 "attack": "executeJavaMethod"
}
```

Configuration stores data only.

---

## Bypassing Schemas

Bad:

```
create random JSON format
```

without updating schema.

---

## Absolute Paths

Bad:

```json
{
 "file": "/home/user/project/assets/file.png"
}
```

Use relative asset identifiers.

---

# Rules For Claude

When modifying configuration:

DO:

- update schemas,
- use configuration models,
- keep data external,
- validate files,
- use prefab references.

DO NOT:

- hardcode gameplay values,
- create classes for data-only objects,
- bypass schemas,
- put executable logic in JSON/TOML,
- use absolute asset paths.
