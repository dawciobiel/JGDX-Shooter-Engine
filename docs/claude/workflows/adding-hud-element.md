# Adding New HUD Element Workflow

## Purpose

This document describes the standard process for adding a new HUD element to JGDX-Shooter-Engine.

The HUD system uses:

- configurable layouts,
- JSON based definitions,
- reusable HUD elements,
- separation between presentation and game logic.

HUD elements should be created as reusable components, not hardcoded directly inside rendering code.

---

# HUD Creation Flow

General workflow:

```

HUD requirement

```
    |

    v
```

Layout definition

```
    |

    v
```

HUD element implementation

```
    |

    v
```

Data binding

```
    |

    v
```

Configuration update

```
    |

    v
```

Runtime validation

```

---

# Step 1 - Define HUD Purpose

Before implementation determine:

- information displayed,
- update frequency,
- required data source,
- visibility rules,
- positioning behaviour.

Examples:

```

Health bar

Ammo counter

Weapon indicator

Objective marker

Dialogue panel

Status effect icon

```

---

# Step 2 - Check Existing HUD Elements

Before creating a new element check:

```

pl.shooter.engine.hud

```

and:

```

pl.shooter.engine.hud.element

```

Existing elements should be reused where possible.

Examples:

```

TextElement

IconElement

PanelElement

TextGroupElement

```

---

# Step 3 - Choose Element Type

Use existing elements whenever possible.

## Text Information

Examples:

```

Ammo count

Player health

Messages

Objectives

```

Use:

```

TextElement

```

---

## Images / Icons

Examples:

```

Weapon icon

Status effect

Crosshair

```

Use:

```

IconElement

```

---

## Containers

Examples:

```

HUD sections

Background panels

Grouped elements

```

Use:

```

PanelElement

TextGroupElement

```

---

# Step 4 - Layout Configuration

HUD layout is configured through:

```

assets/data/configs/hud-layout.json

```

The layout should define:

- position,
- size,
- visibility,
- element type,
- style parameters.

Do not hardcode coordinates in Java.

---

# Step 5 - Positioning

HUD positioning uses:

```

HUDPosition

```

Prefer logical positioning:

Examples:

```

TOP_LEFT

TOP_RIGHT

BOTTOM_LEFT

BOTTOM_RIGHT

CENTER

````

Avoid:

```java
x = 25;
y = 40;
````

unless the value is calculated dynamically.

---

# Step 6 - Create New HUD Element

If existing elements are insufficient:

Create a new class in:

```
pl.shooter.engine.hud.element
```

Follow existing design.

The element should:

* render itself,
* expose configurable properties,
* avoid direct game state ownership.

---

# Step 7 - Data Binding

HUD should receive data from engine state.

Possible sources:

```
GameContext

ECS components

Events
```

Examples:

Health:

```
HealthComponent

        |

        v

HUD update
```

Weapon:

```
WeaponComponent

        |

        v

Ammo display
```

---

# Step 8 - Use Events When Appropriate

For temporary notifications use events.

Examples:

Damage notification:

```
HitNotificationSystem
```

Messages:

```
MessageEvent
```

Dialogue:

```
DialogueEvent
```

Avoid constant polling when an event-driven approach is more suitable.

---

# Step 9 - Testing

Test HUD in different situations:

## Resolution

Check:

* different window sizes,
* scaling,
* fullscreen mode.

## Gameplay

Check:

* value updates,
* visibility changes,
* transitions.

## Performance

Avoid:

* object allocation every frame,
* unnecessary JSON reloads,
* expensive calculations in render loop.

---

# Example: Adding Ammo Display

Flow:

```
Requirement:

Show current ammunition


        |

        v


Add configuration:

hud-layout.json


        |

        v


Create:

TextElement


        |

        v


Bind:

WeaponComponent.ammo


        |

        v


Update during gameplay


        |

        v


Test with weapon switching
```

---

# Example: Adding Weapon Icon

Flow:

```
Add texture:

assets/ui/icons/


        |

        v


Add IconElement


        |

        v


Configure:

hud-layout.json


        |

        v


Bind:

ActiveWeaponState


        |

        v


Validate rendering
```

---

# Common Mistakes

## Hardcoded Layout

Bad:

```java
draw(x, y);
```

inside game code.

Good:

```
hud-layout.json

        |

        v

HUD loader
```

---

## HUD Accessing Systems Directly

Avoid:

```
HUD

calls

WeaponSystem
```

Prefer:

```
GameContext

or

Events
```

---

## Creating Too Many Element Types

Before adding:

```
NewCustomBarElement
```

check if:

```
PanelElement

+

TextElement

+

IconElement
```

can solve the problem.

---

## Updating Every Frame Without Need

Avoid:

```
reload configuration every render
```

Prefer:

```
load once

update values only
```

---

# Rules For Claude

When adding HUD functionality:

DO:

* use hud-layout.json,
* reuse existing elements,
* keep layout configurable,
* separate data and presentation,
* use existing engine context.

DO NOT:

* hardcode positions,
* put gameplay logic into HUD classes,
* access systems directly,
* create duplicate UI elements,
* reload configuration every frame.
