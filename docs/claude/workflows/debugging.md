# Debugging Workflow

## Purpose

JGDX-Shooter-Engine provides logging and debugging infrastructure.

When a problem occurs, the first step is diagnosis.

Do not modify code before understanding the failure source.

---

# Debugging Flow

Expected workflow:

```

Problem report

```

    |

    v

```

Collect logs

```

    |

    v

```

Identify subsystem

```

    |

    v

```

Inspect related code

```

    |

    v

```

Create minimal fix

```

    |

    v

```

Verify behaviour

```

---

# First Steps

Before changing code:

Check:

```

logs/

```

Look for:

- crash logs,
- engine logs,
- stack traces,
- warnings,
- asset loading errors.

---

# Logging System

Configuration:

```

src/main/resources/logback.xml

```

Logging package:

```

src/main/java/pl/shooter/engine/logging/

````

Use existing logging infrastructure.

Do not add random:

```java
System.out.println()
````

for debugging.

Preferred:

```java
logger.info()

logger.warn()

logger.error()

logger.debug()
```

---

# Crash Analysis

When application crashes:

Check:

1. Exception type.
2. Stack trace.
3. First project class in trace.
4. Related subsystem.
5. Configuration/assets involved.

Do not focus only on the last exception line.

The root cause is usually earlier.

---

# Subsystem Identification

Classify the problem first.

## ECS Problems

Check:

```
Entity

Component

EntityFactory

EntityManager

GameSystem
```

Typical issues:

- missing component,
- incorrect entity composition,
- system order problems.

---

## AI Problems

Check:

```
AISystem

BehaviorTreeSystem

DecisionSystem

PathfindingSystem

SteeringSystem
```

Typical issues:

- invalid behaviour tree,
- missing navigation,
- incorrect state transition.

---

## Combat Problems

Check:

```
CombatSystem

DamageSystem

ProjectileSystem

EventBus
```

Typical issues:

- incorrect damage flow,
- missing event,
- projectile lifecycle error.

---

## Configuration Problems

Check:

```
assets/data/configs/

docs/schemas/

config loader

configuration models
```

Typical issues:

- invalid JSON/TOML,
- missing property,
- schema mismatch.

---

## Asset Problems

Check:

```
assets/

AssetManager
```

Typical issues:

- wrong path,
- missing file,
- unsupported format.

---

# Debug Package

Debug-related code:

```
src/main/java/pl/shooter/debug/
```

Use debug tools when available instead of adding temporary code.

---

# Reproduction

Before fixing:

Create a reliable reproduction:

Examples:

- specific map,
- specific weapon,
- specific enemy,
- specific configuration.

Avoid fixing issues that cannot be reproduced.

---

# Code Changes During Debugging

Preferred order:

```
Configuration fix

        |

        v

Data fix

        |

        v

Existing system correction

        |

        v

New code only if necessary
```

Avoid large refactoring during bug fixes.

---

# Testing After Fix

Verify:

## Original problem

- no longer occurs.

## Related systems

- still work.

## Existing functionality

- regression tests pass.

Run:

```
./gradlew test
```

when applicable.

---

# Git During Debugging

Before committing:

Check:

```
git diff
```

Verify:

- only intended files changed,
- no debug leftovers,
- no generated files.

---

# Rules For Claude

When debugging:

DO:

- inspect logs first,
- identify subsystem,
- find root cause,
- make minimal changes,
- verify the fix.

DO NOT:

- randomly modify multiple classes,
- add debug prints permanently,
- ignore stack traces,
- rewrite systems without evidence,
- fix symptoms instead of causes.
