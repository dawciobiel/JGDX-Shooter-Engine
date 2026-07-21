# Logging And Debugging Architecture

## Purpose

This document describes the logging and debugging architecture used by JGDX-Shooter-Engine.

The engine uses structured logging instead of direct console output.

Main principle:

```

Logs explain runtime behaviour.

Debug tools help locate problems.

```

---

# Logging Configuration

Main configuration:

```

src/main/resources/logback.xml

```

The logging backend is based on:

```

SLF4J API

*

Logback implementation

```

Dependencies:

```

org.slf4j:slf4j-api

ch.qos.logback:logback-classic

````

---

# Logging Rules

Use:

```java
private static final Logger log =
    LoggerFactory.getLogger(ClassName.class);
````

Example:

```java
log.info("Player spawned: {}", playerId);

log.debug("Position updated: {}", position);

log.warn("Missing texture: {}", path);

log.error("Failed loading resource", exception);
```

---

# Forbidden Logging

Do not use:

```java
System.out.println()
```

or:

```java
System.err.println()
```

inside engine code.

Reason:

* no log level control,
* no formatting,
* no file output,
* difficult debugging.

---

# Log Levels

## ERROR

Use for:

* unrecoverable failures,
* broken initialization,
* corrupted data.

Example:

```
Unable to load required configuration
```

---

## WARN

Use for:

* recoverable problems,
* missing optional data,
* fallback behaviour.

Example:

```
Missing optional sound file
```

---

## INFO

Use for:

* important lifecycle events.

Examples:

```
Engine started

Map loaded

Entity created
```

---

## DEBUG

Use for:

* detailed runtime diagnostics.

Examples:

```
AI state changed

Collision detected

Entity processed
```

---

## TRACE

Use only for extremely detailed debugging.

Examples:

```
Every frame update

Every component iteration
```

Avoid enabling in normal gameplay.

---

# Log Categories

Recommended categories:

```
engine

assets

ecs

ai

world

combat

audio

input
```

Example:

```java
LoggerFactory.getLogger("ecs");
```

---

# Log Files

Runtime logs are stored in:

```
logs/
```

Possible files:

```
engine logs

crash logs
```

---

# Gradle Log Cleanup

Task:

```
cleanLogs
```

defined in:

```
build.gradle.kts
```

Purpose:

Remove old:

```
crash*.log

engine*.log
```

files.

---

# Debug Package

Location:

```
src/main/java/pl/shooter/debug/
```

Contains development utilities.

Debug code should:

* help diagnose problems,
* not affect gameplay,
* be removable from production.

---

# Debugging ECS

When debugging ECS problems inspect:

## Entity

Check:

* entity existence,
* attached components.

---

## Components

Check:

* incorrect values,
* missing components,
* invalid state.

---

## Systems

Check:

* processing order,
* entity filters,
* event flow.

---

# Debugging Entity Creation

Preferred diagnostic flow:

```
Prefab

    |

EntityFactory

    |

Entity

    |

Components

    |

Systems
```

If entity behaves incorrectly, verify every stage.

---

# Debugging Resources

When resource loading fails check:

1. Path.

2. File existence.

3. Configuration reference.

4. Asset format.

5. Loading code.

---

# Debugging Configuration

Configuration problems should be diagnosed by:

* logging loaded files,
* logging validation failures,
* showing invalid fields.

Avoid silently ignoring invalid configuration.

---

# Crash Handling

Crash logs should contain:

* exception type,
* stack trace,
* engine state if possible,
* active map,
* important entity information.

---

# Performance Debugging

Avoid excessive logging inside:

```
render loop

physics loop

entity iteration
```

unless DEBUG mode is enabled.

Bad:

```java
log.info("Entity updated");
```

inside every frame.

---

Better:

```java
if(log.isDebugEnabled())
{
    log.debug("Entity updated {}", id);
}
```

---

# Debugging Events

Event flow:

```
System

   |

   v

EventBus

   |

   v

Handlers
```

When debugging event problems verify:

* event creation,
* event publication,
* subscriber registration,
* handler execution.

---

# Debugging AI

Useful information:

* current state,
* target,
* path,
* decision result,
* behavior tree node.

Example:

```
ZombieRunner

state=CHASE

target=Player

pathNodes=12
```

---

# Debugging Collision

Check:

* collider dimensions,
* collision layer,
* collision mask,
* movement update order.

---

# Production Rules

Before release:

Disable or reduce:

* TRACE logs,
* excessive DEBUG logs,
* development diagnostics.

Keep:

* ERROR logs,
* important warnings.

---

# Rules For Claude

When adding logging:

DO:

* use SLF4J,
* use meaningful messages,
* include useful context,
* use correct log level,
* protect expensive debug calculations.

DO NOT:

* use System.out,
* spam logs every frame,
* log sensitive information,
* hide errors with empty catch blocks.

When debugging:

DO:

* inspect ECS state,
* inspect events,
* inspect configuration,
* inspect resources.

DO NOT:

* add random print statements,
* bypass architecture to diagnose problems.
