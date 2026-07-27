# GameContext Architecture

## Purpose

`GameContext` is the central dependency container of JGDX-Shooter-Engine.

Location:

```

pl.shooter.engine.context.GameContext

```

Its purpose is to provide controlled access to engine-wide services and shared runtime state.

---

# Dependency Access

Engine systems should receive required dependencies through `GameContext`.

Preferred architecture:

```

GameContext

```

|
+-- EntityManager
|
+-- EventBus
|
+-- Asset services
|
+-- Configuration
|
+-- World services
|
+-- Rendering services

```

````

---

# Design Rules

`GameContext` acts as the main runtime context.

Before creating a new manager or service:

1. Check if an equivalent service already exists.
2. Check if it belongs in `GameContext`.
3. Check if an existing service can be extended.

Do not create additional global access points.

---

# Avoid Singletons

Do not introduce:

```java
public static SomeManager INSTANCE;
````

or similar patterns.

Bad:

```java
SoundManager.getInstance()
```

Preferred:

```java
context.getSoundManager()
```

or dependency injection through constructors.

---

# Systems And GameContext

Systems may receive `GameContext` when they need access to engine services.

Example:

```
MovementSystem

uses:

GameContext
    |
    +-- World
    +-- EntityManager
```

However, systems should not use `GameContext` as a replacement for proper component queries.

---

# ECS Responsibility Separation

Correct:

```
Component

stores data


System

processes entities


GameContext

provides shared services
```

Incorrect:

```
Component

accesses GameContext

and performs gameplay logic
```

---

# Configuration Access

Configuration data should flow through existing configuration systems.

Do not:

* load JSON/TOML directly inside gameplay systems,
* hardcode configuration paths,
* duplicate configuration parsing.

Preferred flow:

```
Configuration files

        |

        v

Configuration loader

        |

        v

Runtime objects

        |

        v

Systems
```

---

# Asset Access

Assets should be managed through engine asset systems.

Do not:

```java
new Texture("assets/path/file.png");
```

inside gameplay code.

Prefer the existing asset management workflow.

Benefits:

* centralized loading,
* caching,
* lifecycle control,
* easier debugging.

---

# Adding New Engine Services

Before adding a new service:

Check:

1. Is it runtime-wide?
2. Is it shared by multiple systems?
3. Does it require lifecycle management?
4. Does it belong to existing service?

If yes, integrate it into the existing context architecture.

---

# Debugging

When a system cannot access required functionality, inspect:

```
GameContext
```

first.

Common problems:

* service not registered,
* missing initialization,
* wrong lifecycle order,
* duplicate service creation.

---

# Rules For Claude

When modifying engine architecture:

DO:

* use existing GameContext,
* reuse existing services,
* keep dependencies explicit,
* follow current initialization flow.

DO NOT:

* create new singleton managers,
* bypass GameContext,
* create static global state,
* load assets/configuration directly from random classes.
