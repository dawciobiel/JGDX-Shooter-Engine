# Creating Prefabs Workflow

## Purpose

JGDX-Shooter-Engine uses prefabs as the primary method for defining game objects.

Prefabs describe entity composition and configuration without requiring hardcoded entity creation.

Main locations:

```

assets/entities/prefabs/
assets/data/prefabs/

```

Related engine classes:

```

EntityFactory
EntityTemplate
Entity
Component

```

---

# Prefab Creation Flow

The expected workflow:

```

Design object

```

    |

    v

```

Create configuration/schema data

```

    |

    v

```

Create prefab definition

```

    |

    v

```

EntityFactory loads prefab

```

    |

    v

```

Entity created with components

```

    |

    v

```

Systems process entity

```

---

# Before Creating A New Prefab

Check existing prefabs first.

Location:

```

assets/entities/prefabs/

```

Look for similar objects:

Examples:

```

PLAYER_soldier

ENEMY_zombie_runner

WEAPON_glock_17

PICKUP_9mm_std

PROJECTILE_bullet_std

```

Reuse existing patterns whenever possible.

---

# Prefab Naming Convention

Existing convention:

```

TYPE_name

```

Examples:

```

PLAYER_soldier

ENEMY_zombie_runner

WEAPON_railgun_std

PROJECTILE_rocket_std

PICKUP_energy_std

```

Use uppercase category prefix.

Common prefixes:

```

PLAYER
ENEMY
WEAPON
PROJECTILE
PICKUP
PROP
INTERACTABLE
TRIGGER
NPC

```

---

# Component Selection

A prefab defines which components an entity receives.

Example:

Enemy entity:

```

TransformComponent

*

HealthComponent

*

AIComponent

*

BehaviorTreeComponent

*

RendererComponent

*

ColliderComponent

```

Do not add components without understanding which system consumes them.

Before adding a component:

Check:

```

component

```

    |

    v

```

system using component

```

---

# Adding A New Enemy

Typical workflow:

1. Add prefab:

```

assets/entities/prefabs/ENEMY_new_enemy

```

1. Add required configuration.

2. Add textures/audio if required.

3. Verify schemas.

4. Test entity spawning.

5. Add documentation if gameplay behaviour changes.

---

# Adding A New Weapon

Typical components:

```

WeaponComponent

WeaponStats

ActiveWeaponState

RendererComponent

SoundComponent

```

Additional components depend on weapon behaviour.

Examples:

Projectile weapon:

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

---

# Configuration Validation

Before changing prefab structure check:

```

docs/schemas/

```

Important schemas:

```

entity.schema.json

weapon.schema.json

projectile.schema.json

character.schema.json

````

Keep JSON structure compatible with schemas.

---

# Avoid Hardcoded Entities

Do not create gameplay objects like:

```java
Entity enemy = new Entity();
enemy.addComponent(...);
````

inside gameplay systems.

Preferred:

```
Prefab

        |

        v

EntityFactory

        |

        v

Entity
```

---

# Debugging Prefab Problems

When prefab does not work:

Check:

1. File path.

2. Naming convention.

3. JSON/TOML syntax.

4. Schema compatibility.

5. Missing components.

6. Missing assets.

7. Required system exists.

---

# Rules For Claude

When adding new game objects:

DO:

* create prefab first,
* reuse existing components,
* check schemas,
* follow naming conventions,
* update documentation.

DO NOT:

* create entities manually in random classes,
* duplicate existing prefabs,
* bypass EntityFactory,
* hardcode asset paths,
* add unused components.
