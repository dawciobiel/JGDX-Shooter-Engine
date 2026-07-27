# Configuration And Schema Workflow

## Purpose

JGDX-Shooter-Engine uses data-driven configuration.

Configuration files define engine, gameplay and object behaviour.

Before changing any configuration file, verify the related schema and Java model.

---

# Configuration Locations

Global configuration:

```

assets/data/configs/

```

Schemas:

```

docs/schemas/

```

Configuration loading:

```

src/main/java/pl/shooter/engine/config/

```

Configuration models:

```

src/main/java/pl/shooter/engine/config/models/

```

---

# Configuration Workflow

Expected flow:

```

Schema

```

|

v

```

Configuration file

```

|

v

```

Loader

```

|

v

```

Java model

```

|

v

```

Engine systems

```

A configuration change should keep all layers compatible.

---

# Before Changing Configuration

Check:

1. Existing schema.

2. Java model.

3. Configuration loader.

4. Systems consuming the data.

Do not modify only one layer.

---

# Available Schemas

Location:

```

docs/schemas/

```

Important schemas:

```

entity.schema.json

weapon.schema.json

projectile.schema.json

character.schema.json

ammo.schema.json

dialogue.schema.json

engine_config.schema.json

gameplay_config.schema.json

map_completion.schema.json

i18n.schema.json

```

---

# Adding A New Configuration Property

Required steps:

## 1. Update Schema

Example:

```

docs/schemas/entity.schema.json

```

Add the new property definition.

---

## 2. Update Java Model

Find related model:

```

src/main/java/pl/shooter/engine/config/models/

```

Add matching field.

---

## 3. Update Loader

Check:

```

src/main/java/pl/shooter/engine/config/loader/

```

Verify the property is loaded correctly.

---

## 4. Update Documentation

If the property affects gameplay:

update:

```

docs/

```

---

# Entity Configuration

Entity-related data should follow:

```

entity.schema.json

```

Typical flow:

```

entity definition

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

Do not bypass the configuration system.

---

# Weapon Configuration

Weapon changes must consider:

```

weapon.schema.json

```

Related:

```

WeaponComponent

WeaponStats

CombatSystem

```

Before adding fields:

check whether the data already exists.

---

# Projectile Configuration

Projectile changes:

Schema:

```

projectile.schema.json

```

Related:

```

ProjectileComponent

ProjectileSystem

```

Projectile behaviour should remain data-driven.

---

# Validation Rules

When editing JSON:

Check:

- syntax,
- schema compatibility,
- required fields,
- data types,
- naming conventions.

Avoid adding:

- undocumented properties,
- duplicate fields,
- unused configuration values.

---

# TOML Configuration

Example:

```

assets/data/configs/engine.toml

```

Before modifying:

check:

```

engine_config.schema.json

```

and related Java configuration models.

---

# Configuration Naming

Use existing naming style.

Examples:

```

snake_case

```

for configuration fields.

Avoid:

```

randomNamingStyle

```

unless existing format requires it.

---

# Debugging Configuration Problems

Check:

```

configuration file

```

    |

    v

```

schema

```

    |

    v

```

loader

```

    |

    v

```

model

```

    |

    v

```

consumer system

```

Common problems:

- missing field,
- wrong type,
- loader not updated,
- model mismatch,
- unused property.

---

# Rules For Claude

When modifying configuration:

DO:

- check schema first,
- update Java models,
- verify loaders,
- update documentation,
- keep data-driven design.

DO NOT:

- add fields without schema changes,
- hardcode configuration values,
- bypass configuration loaders,
- duplicate existing properties,
- create undocumented formats.

```

Po zapisaniu:

```bash
git status --short
```

Na tym etapie `docs/claude/workflows` zaczyna już opisywać główne ścieżki rozwoju silnika:

```text
creating-prefab.md
adding-weapon.md
adding-enemy.md
adding-hud-element.md
adding-map.md
configuration-schema.md
