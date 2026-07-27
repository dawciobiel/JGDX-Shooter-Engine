# Testing Architecture

## Purpose

This document describes the testing strategy used by JGDX-Shooter-Engine.

The goal is to maintain engine reliability while keeping tests fast and independent from graphical runtime.

Main principle:

```

Test game logic separately from rendering and platform runtime.

```

---

# Test Structure

Main location:

```

src/test/java/

```

Package structure follows production code:

```

src/main/java/pl/shooter/engine/

src/test/java/pl/shooter/engine/

```

Example:

Production:

```

engine/ecs/systems/CombatSystem.java

```

Test:

```

engine/ecs/systems/CombatSystemTest.java

```

---

# Testing Stack

Current testing libraries:

```

JUnit 5

Mockito

```

Responsibilities:

JUnit:

- assertions,
- test lifecycle,
- parameterized tests.

Mockito:

- mocks,
- fake dependencies,
- isolation of systems.

---

# Test Categories

## Unit Tests

Preferred test type.

Test:

- components,
- models,
- loaders,
- algorithms,
- utility classes,
- isolated systems.

Example:

```

HealthComponentTest

WeaponConfigLoaderTest

PathfindingTest

```

---

## Integration Tests

Used when multiple engine modules cooperate.

Examples:

```

EntityFactory + Components

EventBus + Systems

MapLoader + ECS

```

Keep integration tests limited.

---

## Runtime Tests

Avoid unless required.

Examples:

- full LibGDX application,
- rendering window,
- GPU tests.

These tests are:

- slow,
- platform dependent,
- harder to debug.

---

# ECS Testing Strategy

The ECS architecture should allow isolated testing.

Preferred:

```

Create Entity

```

    |

```

Add Components

```

    |

```

Run System

```

    |

```

Verify Result

```

Avoid:

```

Start complete game

```

    |

```

Wait

```

    |

```

Check result

```

---

# Component Tests

Components usually require simple tests.

Example:

```

HealthComponent

Test:

* initial health
* damage
* healing
* death state

```

Components should not require:

- rendering,
- assets,
- LibGDX context.

---

# System Tests

Systems should be tested with minimal ECS world.

Example:

```

CombatSystemTest

Create:

Entity A
+
WeaponComponent

Entity B
+
HealthComponent

Run system

Verify:

damage applied

```

---

# Event Testing

Event system tests should verify:

- event creation,
- event delivery,
- handler execution.

Example:

```

Create Event

```

    |

```

Publish

```

    |

```

Verify Handler Called

```

Do not test event system through rendering.

---

# Configuration Testing

Configuration tests should verify:

- loading,
- parsing,
- validation,
- invalid input handling.

Example:

```

weapon.schema.json

```

    |

```

valid JSON

```

    |

```

WeaponModel

```

and:

```

invalid JSON

```

    |

```

expected error

```

---

# JSON Schema Tests

Every important configuration type should have validation tests.

Examples:

```

entity.schema.json

weapon.schema.json

projectile.schema.json

```

Tests should include:

- valid example,
- missing required field,
- invalid type,
- invalid enum.

---

# Mocking Rules

Use mocks for:

- external systems,
- filesystem,
- audio,
- rendering,
- event consumers.

Example:

Good:

```

Mock ResourceManager

```

Bad:

```

Load real 500MB asset package

```

---

# Testing Game Objects

Entities should be tested through:

```

EntityFactory

```

not manual construction.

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

# Testing AI

AI tests should verify decisions.

Example:

Input:

```

enemy far from player

```

Expected:

```

MOVE_TO_TARGET

```

Input:

```

enemy in attack range

```

Expected:

```

ATTACK

```

Do not test AI through animation.

---

# Testing Pathfinding

Pathfinding tests should use deterministic maps.

Verify:

- path exists,
- path length,
- obstacles handled,
- unreachable targets.

Avoid random maps.

---

# Testing Save System

Verify:

- save creation,
- loading,
- data restoration,
- version migration.

Example:

```

Player state

```

    |

```

Save

```

    |

```

Load

```

    |

```

Compare state

```

---

# Test Naming

Preferred:

```

methodName_condition_expectedResult

```

Example:

```

applyDamage_whenHealthReachesZero_setsDeadState()

```

---

# Test Independence

Each test should:

- create own state,
- clean resources,
- not depend on execution order.

Avoid:

```

testA creates data for testB

```

---

# Performance Rules

Tests should be:

- deterministic,
- fast,
- isolated.

Avoid:

- sleeping,
- real-time waiting,
- unnecessary asset loading.

---

# Adding New Feature

Workflow:

## Step 1

Implement feature.

---

## Step 2

Create unit tests.

---

## Step 3

Add integration test if systems communicate.

---

## Step 4

Verify existing tests.

---

# Common Mistakes

## Testing Implementation Instead Of Behaviour

Bad:

```

verify private field value

```

Better:

```

verify observable result

```

---

## Starting Full Game For Every Test

Bad:

```

launch DesktopLauncher()

```

Better:

```

create minimal test context

```

---

## Ignoring Edge Cases

Test:

- empty values,
- maximum values,
- invalid configuration,
- missing resources.

---

# Rules For Claude

When adding tests:

DO:

- prefer JUnit 5,
- isolate systems,
- use Mockito where needed,
- test behaviour,
- create deterministic scenarios.

DO NOT:

- require graphical runtime,
- load full game for unit tests,
- depend on test order,
- test private implementation details,
- skip tests for new systems.
