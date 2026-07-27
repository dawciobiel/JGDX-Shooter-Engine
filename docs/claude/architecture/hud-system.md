# HUD And UI System Architecture

## Purpose

This document describes the HUD and UI architecture used by JGDX-Shooter-Engine.

The HUD system is designed to be configurable and data-driven.

Main principle:

```

Configuration defines layout.

Java classes render and process elements.

```

Avoid hardcoding HUD positions and content inside Java code.

---

# HUD Package Structure

Main location:

```

src/main/java/pl/shooter/engine/hud/

```

Current structure:

```

hud/

├── element
└── HUDPosition

```

---

# HUD Configuration

Main configuration file:

```

assets/data/configs/hud-layout.json

```

HUD layout should define:

- element positions,
- sizes,
- visibility,
- references,
- grouping.

---

# HUD Architecture Overview

Runtime flow:

```

hud-layout.json

```

    |

    v

```

HUD configuration loader

```

    |

    v

```

HUD elements

```

    |

    v

```

UISystem

```

    |

    v

```

Rendering

```

---

# HUD Elements

HUD elements are represented by classes.

Current elements include:

```

IconElement

PanelElement

TextElement

TextGroupElement

```

---

# HUDPosition

Class:

```

pl.shooter.engine.hud.HUDPosition

```

Purpose:

Represents element placement.

Should contain:

- coordinates,
- alignment,
- anchor information.

Avoid embedding screen coordinates directly in rendering code.

---

# IconElement

Purpose:

Displays graphical HUD elements.

Examples:

- weapon icons,
- status icons,
- indicators.

Should contain:

- texture reference,
- position,
- visibility state.

It should not contain gameplay logic.

---

# PanelElement

Purpose:

Represents container/background elements.

Examples:

- HUD panels,
- frames,
- background areas.

Panel layout should be configurable.

---

# TextElement

Purpose:

Displays dynamic text.

Examples:

- health,
- ammo,
- score,
- messages.

The element should receive data from game state.

It should not directly modify gameplay.

---

# TextGroupElement

Purpose:

Groups related text elements.

Examples:

```

Ammo:

30 / 120

Weapon name

Reload state

```

Useful for complex HUD sections.

---

# UISystem

Location:

```

src/main/java/pl/shooter/engine/ecs/systems/UISystem.java

```

Responsibilities:

- update UI state,
- process HUD data,
- render UI elements.

It should not:

- own gameplay state,
- modify entities directly.

---

# HUD Data Flow

Example:

Player health:

```

HealthComponent

```

    |

    v

```

UISystem

```

    |

    v

```

TextElement

```

    |

    v

```

Rendered HUD

```

---

# HUD And ECS

HUD reads game state from ECS.

Example:

```

Player Entity

*

HealthComponent

*

WeaponComponent

```

    |

    v

```

UISystem

```

    |

    v

```

HUD

````

The HUD should display state.

It should not become the source of gameplay state.

---

# HUD Configuration Rules

Prefer:

```json
{
    "type": "text",
    "id": "player_health",
    "position": {
        "x": 20,
        "y": 20
    }
}
````

over:

```java
new TextElement(20,20);
```

---

# Adding New HUD Element

Workflow:

## Step 1

Check existing elements:

```
IconElement

PanelElement

TextElement

TextGroupElement
```

---

## Step 2

Extend configuration schema if required.

---

## Step 3

Create element class only if existing types are insufficient.

---

## Step 4

Add rendering support.

---

## Step 5

Add tests.

---

# HUD Scaling

HUD should support different resolutions.

Avoid:

```
absolute pixel assumptions
```

Prefer:

- anchors,
- relative positioning,
- scaling rules.

---

# HUD And Localization

Text displayed in HUD should support localization.

Use:

```
assets/lang/
```

instead of hardcoded strings.

Bad:

```java
text = "Health";
```

Better:

```
localization key
```

---

# HUD And Assets

HUD graphics belong in:

```
assets/ui/
```

Examples:

```
assets/ui/icons/

assets/ui/crosshairs/
```

Do not place UI graphics in:

```
assets/data/textures/entities/
```

unless they are entity graphics.

---

# HUD Performance

Avoid:

- recreating elements every frame,
- unnecessary texture loading,
- excessive string allocation.

Prefer:

- reusable elements,
- cached resources,
- state-based updates.

---

# Debugging HUD

When HUD is incorrect check:

1. Configuration file.

2. Element creation.

3. Position calculation.

4. Data source.

5. Rendering.

---

# Common Mistakes

## Hardcoded Positions

Bad:

```java
healthBar.setPosition(20,20);
```

Better:

```
hud-layout.json
```

---

## HUD Controls Gameplay

Bad:

```
HUD changes player health
```

Better:

```
Gameplay systems

        |

        v

HUD display
```

---

## Duplicated UI Logic

Bad:

```
Ammo display logic in weapon system
```

Better:

```
WeaponComponent

        |

        v

UISystem
```

---

## Creating One Giant HUD Class

Avoid:

```
HUDManager

contains:

all rendering

all data

all gameplay references
```

Use separate elements.

---

# Rules For Claude

When modifying HUD:

DO:

- keep HUD configurable,
- use hud-layout.json,
- use existing element classes,
- separate UI from gameplay,
- use localization,
- use ECS state as data source.

DO NOT:

- hardcode coordinates,
- create gameplay logic in HUD,
- bypass configuration,
- duplicate entity state,
- create one monolithic HUD class.
