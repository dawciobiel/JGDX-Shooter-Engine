# Event System Architecture

## Purpose

This document describes the event architecture used by JGDX-Shooter-Engine.

The event system provides communication between independent engine systems.

Main principle:

```

Systems communicate through events.

Systems should not directly depend on each other.

```

Events represent facts or requests that happened in the game.

---

# Event Package Structure

Main location:

```

src/main/java/pl/shooter/engine/events/

```

Current structure:

```

events/

├── Event
├── EventBus
├── EventHandler
│
├── Combat events
├── Player events
├── World events
├── Dialogue events
└── Audio/UI events

```

---

# Event Architecture Overview

Communication flow:

```

System A

```

|

v

```

EventBus

```

|

v

```

System B

```

Example:

```

CombatSystem

```

|

v

```

ShootEvent

```

|

+----------------+
|                |
v                v

```

SoundSystem      UISystem

```

---

# Event Base Type

All events should inherit from:

```

Event

```

The base event represents a message exchanged through the engine.

Events should contain:

- data,
- context,
- references required by receivers.

Events should not execute logic.

---

# EventBus

Main responsibility:

- registering listeners,
- publishing events,
- dispatching events.

Example:

```

publish(event)

```

    |

    v

```

EventBus

```

    |

    v

```

Registered handlers

```

---

# EventHandler

Receivers implement event handling.

Example:

```

Event

```

    |

    v

```

EventHandler

```

    |

    v

```

System reaction

```

Handlers should process events.

They should not create unnecessary dependencies.

---

# Event Categories

## Combat Events

Examples:

```

ShootEvent

BulletFiredEvent

ReloadEvent

EmptyWeaponEvent

DeathEvent

```

Used by:

- CombatSystem,
- SoundSystem,
- UISystem,
- Effects systems.

---

## Damage Events

Damage flow:

```

Collision

```

|

v

```

DamageRequest

```

|

v

```

DamageSystem

```

|

v

```

DeathEvent

```

Damage should not directly call entity methods.

---

## World Events

Examples:

```

MapCompletedEvent

TriggerEvent

TerrainChangeEvent

```

Used for:

- progression,
- save system,
- scripting,
- UI.

---

## Dialogue Events

Examples:

```

DialogueEvent

MessageEvent

```

Used by:

- narrative systems,
- UI systems.

---

## Audio Events

Examples:

```

IdleSoundEvent

SustainedSoundEvent

TauntEvent

```

Audio systems react to events.

Gameplay systems do not directly play sounds.

---

# Event Design Rules

Events should describe something that happened.

Good:

```

PlayerShotEvent

```

Meaning:

"The player fired a weapon."

Bad:

```

PlayGunSoundEvent

```

Because audio implementation detail should stay inside audio systems.

---

# Request Events vs Notification Events

Two event types exist conceptually.

## Notification

Something already happened.

Example:

```

DeathEvent

```

Meaning:

"An entity died."

---

## Request

Something should happen.

Example:

```

ShootRequest

```

Meaning:

"Try to shoot."

---

# Event Data

Events should contain only required information.

Good:

```

ShootEvent

* shooter entity
* weapon entity
* position
* direction

```

Bad:

```

ShootEvent

* WeaponComponent
* Texture
* Renderer
* Sound

```

---

# ECS And Events

Events should use entity identifiers.

Example:

```

Entity ID

instead of

direct Entity reference

```

This reduces coupling.

---

# Combat Example

Incorrect:

```

CombatSystem

```

|

v

```

SoundSystem.play()

```

Correct:

```

CombatSystem

```

|

v

```

ShootEvent

```

|

v

```

SoundSystem

```

---

# Save Example

Incorrect:

```

MapSystem

```

|

v

```

SaveSystem.save()

```

Correct:

```

MapCompletedEvent

```

|

v

```

SaveSystem

```

---

# HUD Example

Incorrect:

```

WeaponSystem

```

|

v

```

HUD.updateAmmo()

```

Correct:

```

AmmoChangedEvent

```

|

v

```

UISystem

```

---

# AI Example

Incorrect:

```

AISystem

```

|

v

```

WeaponSystem.fire()

```

Correct:

```

AI decision

```

|

v

```

ShootEvent

```

|

v

```

CombatSystem

```

---

# Event Lifetime

Events are temporary messages.

They should not become persistent state.

Do not store:

```

List<Event>

```

as game state.

---

# Adding New Event

Workflow:

## Step 1

Check if existing event can be reused.

---

## Step 2

Create event class.

Example:

```

NewFeatureEvent

````

---

## Step 3

Register handlers.

---

## Step 4

Add tests.

---

# Event Testing

Test:

- event creation,
- event delivery,
- handler execution,
- no unwanted side effects.

Avoid testing through rendering.

---

# Common Mistakes

## Direct System Calls

Bad:

```java
damageSystem.applyDamage();
````

Better:

```
DamageRequest

        |

        v

DamageSystem
```

---

## Events Containing Logic

Bad:

```java
event.execute();
```

Events are data.

---

## Too Many Events

Avoid creating events for every small operation.

Example:

Bad:

```
MoveLeftEvent
MoveRightEvent
StopMovingEvent
```

Prefer appropriate state/components.

---

## God Event

Bad:

```
GameEvent

contains everything
```

Use specialized events.

---

# Performance Rules

Avoid:

- allocating huge numbers of events every frame,
- sending events for unchanged state,
- storing events permanently.

Prefer:

- events for important state transitions,
- batching where appropriate.

---

# Rules For Claude

When modifying event systems:

DO:

- use EventBus,
- create focused events,
- keep systems loosely coupled,
- pass data through events,
- use events between major subsystems.

DO NOT:

- call unrelated systems directly,
- put logic inside events,
- use events as replacement for components,
- create unnecessary event types,
- create global god events.
