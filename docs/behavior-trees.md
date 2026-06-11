# Behavior Tree Documentation

The engine uses LibGDX AI's behavior tree implementation. Trees are defined in `.tree` files.

## Composition
To promote modularity, entities can be composed of multiple behavior modules. Instead of one large file, define several smaller trees and combine them in the `BehaviorTree` component.

### Configuration
In your entity prefab `config.json`, use the `BehaviorTree` component with a list of paths:

```json
"BehaviorTree": {
  "treePaths": [
    "entities/ai/modules/basic_wander.tree",
    "entities/ai/modules/alert_global.tree"
  ]
}
```

The system combines these trees into a root `Selector` node.

## AI Ranges
All distance-based AI parameters (like `detectRange`, `range` in `GossipAlliesAction`) are in **World Units**, not pixels. This ensures consistent behavior regardless of the screen resolution.
- Ensure your assets and game world are consistently scaled using these world units.
