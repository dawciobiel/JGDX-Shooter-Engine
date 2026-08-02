# Behavior Tree Documentation

The engine uses LibGDX AI's behavior tree implementation. Trees are defined in `.tree` files.

## Composition

To promote modularity, entities can be composed of multiple behavior modules. Instead of one large
file, define several smaller trees and combine them in the `BehaviorTree` component.

### Configuration

In your entity prefab `config.json`, use the `BehaviorTree` component with a list of paths:

```json
"BehaviorTree": {
  "treePaths": [
    "assets/entities/ai/zombie_standard.tree",
    "assets/entities/ai/modules/alert_global.tree"
  ]
}
```

The system combines these trees into a root `Selector` node.

Paths are **full paths from the repository root**, starting with `assets/`, like every other asset
and config reference in the project. `BehaviorTreeWiringTest` enforces this, along with the file
actually existing.

## A tree only runs if a prefab points at it

This is the single easiest thing to get wrong here, and it fails silently.

`AISystem` skips any entity that *has* a `BehaviorTree` component and drives everything else itself.
So an entity with no `BehaviorTree` runs the legacy `AIComponent.behavior` path — wander, and chase
the player once inside `detectRange` — no matter what `.tree` files exist on disk with its name on
them.

`ENEMY_zombie_marksman_std` sat in exactly that state: `zombie_marksman.tree` was written, correct
and committed, and no prefab referenced it. The marksman therefore charged the player, which is the
opposite of what its own tree described. Nothing logged, nothing failed.

There is a second, quieter version of the same trap. If a tree fails to parse,
`BehaviorTreeSystem` logs one error and clears `treePaths` — but the component stays, so `AISystem`
goes on skipping the entity and it ends up **completely inert**. Watch for
`Failed to load and compose Behavior Trees` in `logs/engine.log` after editing a `.tree`.

Both are covered by tests: `BehaviorTreeWiringTest` fails on an unreferenced tree file, and
`MarksmanBehaviorTreeTest` parses the real file and steps it.

## Do not take the same action from both a tree and a Decision

`DecisionSystem` is registered **after** `BehaviorTreeSystem` in `PlayState`, and it starts by
resetting `IntentComponent.wantsToShoot` and `wantsToMelee` to false before recomputing them from
its own range bands. So a `Decision` with a `SHOOT` action does not merely duplicate a tree's
`shoot` node — it **overrides** it every frame, and the ranges chosen in the tree never apply.

Carrying both components is fine, and common; only the overlap is a defect:

- `ENEMY_spider_robot` — `Decision` provides `SHOOT`, `spider_robot.tree` only chases. They compose.
- the five melee zombies — `Decision` provides `MELEE` via
  `templates/combat/melee_basic.json`, their tree provides movement. They compose.
- `ENEMY_zombie_marksman_std` — the tree shoots, so its `Decision` was removed.

`BehaviorTreeWiringTest.noPrefabTakesTheSameActionFromBothATreeAndADecision` guards this.

## Custom Actions Reference

### `DodgeAction` (Dodger)

Makes the AI strafe sideways relative to the target to avoid being hit.

- `strafeDistance`: Distance to offset sideways (default: 120).
- `changeDirectionInterval`: Time between direction switches (default: 1.5s).
- `preferredRange`: Distance AI tries to keep from target (default: 300).

### `KiteAction` (Sniper/Kiter/Marksman)

Makes the AI maintain a "sweet spot" range from the target: `Flee` when closer than `minRange`,
`Seek` when further than `maxRange`, and stop inside the band. It also checks the map before
retreating, so a cornered unit stands and fights instead of grinding into a wall.

- `minRange`: If closer than this, AI will flee (default: 250).
- `maxRange`: If further than this, AI will seek (default: 450).
- `speedMultiplier`: Speed factor while kiting (default: 1.0).

**Mind the speed ceiling.** Kiting cannot outrun the player. The player runs at `baseSpeed` 260
(`templates/movement/player_standard.json`) while `standard_walker` enemies walk at 100; even at
`speedMultiplier` 1.3 that is 130. So kiting reads as *giving ground under fire*, never as escaping.
A unit that is genuinely meant to get away needs a faster movement template, not a bigger
multiplier.

## Who uses which tree

| Prefab | Tree | Shape |
| --- | --- | --- |
| `ENEMY_zombie_shambler` | `zombie_standard.tree` | chase, flee under 20 HP, investigate |
| `ENEMY_zombie_runner` | `zombie_standard.tree` | as above |
| `ENEMY_zombie_telepath` | `zombie_standard.tree` + `modules/alert_global.tree` | chase, alerts everyone |
| `ENEMY_zombie_shouter` | `zombie_standard.tree` + `modules/alert_los.tree` | chase, alerts what it can see |
| `ENEMY_zombie_marksman_std` | `zombie_marksman.tree` | kite 250–550, shoot, `detectRange` 700 |
| `ENEMY_zombie_sniper` | `zombie_sniper.tree` | kite 600–1200, shoot, `detectRange` 1600 |
| `ENEMY_zombie_dodger` | `zombie_dodger.tree` | strafe at 300, shoot |
| `ENEMY_spider_robot` | `spider_robot.tree` | chase only; shooting comes from `Decision` |
| `ENEMY_spider_robot_boss` | `spider_robot_boss.tree` | alerts at 1500, melee under 150, shoot to 1000, investigates, patrols |

`detectRange` must cover the firing band, because `CanSeePlayer` gates the whole combat branch on
it. The marksman inherited 150 from `templates/ai/passive_wander.json`, well below its own 250–550
band, and needed an explicit override.

One tree is deliberately unreferenced and listed in
`BehaviorTreeWiringTest.ACCEPTED_ORPHANS`: `zombie_runner.tree`, because the runner runs the generic
tree and switching it is a balance decision. See `docs/tasks.md`.

`ENEMY_spider_robot_boss` is worth reading as a worked example of the two rules above. It is a copy
of the ordinary spider — same health, score, atlas and blaster — differing only in its tree, its
`detectRange` and its colour, and even that needed two non-obvious departures from a plain copy:

- it must **not** take the `combat/melee_basic.json` template, because that template carries a
  `Decision` with `MELEE` while the boss tree has its own `melee` node. `MeleeTrait`, which
  `CombatSystem` needs to deal the damage, is therefore declared directly in the prefab.
- `detectRange` had to rise to 1200. The tree shoots out to 1000, and `CanSeePlayer` gates the whole
  combat branch, so with the 150 it inherited from `templates/ai/passive_wander.json` the boss would
  never have opened fire.

## AI Ranges

All distance-based AI parameters (like `detectRange`, `range` in `GossipAlliesAction`) are in
**World Units**, not pixels. This ensures consistent behavior regardless of the screen resolution.

- Ensure your assets and game world are consistently scaled using these world units.
