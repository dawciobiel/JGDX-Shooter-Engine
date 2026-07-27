# Prefab Composition & Template Conventions

This document defines the architecture and naming conventions for the compositional prefab system (Mixins/Templates) in the JGDX Shooter Engine.

## Architecture Overview

Instead of deep inheritance trees, we use **Composition over Inheritance**. Entities are built by merging multiple "Template" files into a final "Prefab".

### How it works

1. **Templates**: Small, domain-specific files defining one or more components.
2. **Merging Logic**: Templates are applied in the order they appear in the `templates` array. Each
   subsequent template (and finally the main prefab) can overwrite properties from previous ones
   (**Deep Merge** for maps, **Overwrite** for primitives and lists).
3. **Per-instance overrides**: The last layer of the merge. A single entity placed on a map can
   override any component field via `comp.*` properties on its Tiled object, without touching the
   prefab shared by every other instance of that type. Same merge rules as above; see
   [architektura-map.md](architektura-map.md#per-instancyjne-overridey-komponentów-comp).

The resulting precedence chain:

```text
parent → templates (in order) → prefab → per-instance overrides (TMX comp.*)
```

Resolved prefabs are cached and shared, so `PrefabService.withOverrides` merges into a copy and never mutates them.

---

## Directory Structure

Templates are stored in `assets/entities/templates/` and grouped by their functional domain:

| Directory | Responsibility | Example Files |
| :--- | :--- | :--- |
| `base/` | Foundation for entity types. | `enemy_default.json`, `pickup_base.json` |
| `combat/` | Weapon, Attack, and Damage configuration. | `melee_fast.json`, `ranged_sniper.json` |
| `movement/` | Velocity and Steering settings. | `fast_scout.json`, `heavy_tank.json` |
| `ai/` | Decision making and behavior patterns. | `aggressive_chase.json`, `passive_wander.json` |
| `visuals/` | Renderer, Animation, and Texture settings. | `zombie_standard.json`, `robot_large.json` |
| `stats/` | Health and resistance archetypes. | `glass_cannon.json`, `hardened_armor.json` |

---

## Naming Conventions

### File Names

- **Format**: `snake_case.json`
- **Principle**: Names should describe the **Archetype** or **Trait**, not the entity using it.
- **Good**: `fast_stalker.json`, `bullet_resistant.json`
- **Bad**: `config_1.json`, `zombie_logic.json`, `zombie_red_color.json`

### Template Contents

- **Single-Responsibility**: A template should only contain components relevant to its domain (e.g., a `movement` template should NOT contain `Health` components).
- **Atomic Components**: If a component has multiple properties (e.g., `Renderer.properties`), include all related properties to ensure the template is self-consistent.

---

## Example Usage

Building a **Zombie Runner**:

```json
{
  "version": "1.0.0",
  "type": "ENEMY",
  "templates": [
    "templates/base/enemy_default.json",
    "templates/movement/fast_scout.json",
    "templates/visuals/zombie_standard.json",
    "templates/combat/melee_basic.json"
  ],
  "components": {
    "Name": { "name": "Zombie Runner" },
    "Health": { "hp": 75 }
  }
}
```

## Best Practices

1. **Order Matters**: Put more specific templates later in the list.
2. **Avoid Circularity**: Templates should not include other templates (keep them flat for clarity).
3. **Prefer Mixins**: If many entities share a tweak (e.g., "Glow Effect"), create a dedicated `visuals/effect_glow.json` mixin.
