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

A behaviour tree is now **the only thing that moves an enemy**. There is no fallback: an entity
whose `BehaviorTree` is missing, misspelt or unparseable simply stands there, however many `.tree`
files sit on disk with its name on them.

That was not always so, and the history explains why the guard tests exist. Until the legacy
`AIComponent.behavior` path was retired, an entity with no `BehaviorTree` was driven by a separate
system that made it wander and chase — so a missing tree looked like *working, if odd,* AI rather
than a broken unit. `ENEMY_zombie_marksman_std` sat in exactly that state: `zombie_marksman.tree` was
written, correct and committed, and no prefab referenced it, so the marksman charged the player —
the opposite of what its own tree described. Nothing logged, nothing failed.

There is a second, quieter version of the same trap, and it is still live. If a tree fails to parse,
`BehaviorTreeSystem` logs one error and clears `treePaths`; the component stays, and the unit ends up
**completely inert**. Watch for `Failed to load and compose Behavior Trees` in `logs/engine.log`
after editing a `.tree`.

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

## A side-effect node must not be its own branch

Found the hard way in `zombie_standard.tree`, which four enemies were using.

Its root selector began with `sequence { canSeePlayer, spottedPlayer }`. `SpottedPlayerAction` only
publishes the player's position to the `GlobalBlackboard` — pure side effect — but it returns
`SUCCEEDED`. A selector stops at its first succeeding child, so that branch **ended the whole tree**
and the branch holding `chasePlayer` never ran while the player was in sight.

Measured with the player 200 units away and `detectRange` 400: `steering.behavior` stayed `null`,
complete stillness. Move the player out to 900 and it became `Seek`. The behaviour was exactly
inverted — **a zombie froze when it saw you and gave chase once it lost you** — and nothing reported
it, because standing still reads as an idle animation.

The rule that follows: **put a side effect inside the sequence that ends with the action**, never
beside it.

```text
# wrong — ends the selector before anything moves
selector
  sequence
    canSeePlayer
    spottedPlayer
  sequence
    chasePlayer

# right — the side effect happens on the way to the action
selector
  sequence
    canSeePlayer
    spottedPlayer
    chasePlayer
```

`ZombieBehaviorTreeTest` locks this down by stepping both zombie trees and asserting the zombie
actually moves toward a player it can see. Reverting the tree to the shape above fails it.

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

### `FollowPathAction` (any chaser)

Walks the route `PathfindingSystem` computed, instead of heading straight at the target.

- `tileSize`: tile size the path nodes are expressed in (default: 32).
- `pathOffset`: how far ahead along the path to aim (default: 25).
- `predictionTime`: seconds of lookahead (default: 0.2).
- `speedMultiplier`: multiplies `baseSpeed` while following (default: 1.0).

**Put it in a selector above `chasePlayer`.** It returns `FAILED` when there is no usable route — a
path of one node is the cell the unit already stands in — so the unit paths when it can and heads
straight for the target when it cannot:

```text
selector
  followPath
  chasePlayer
```

**Why it had to be written.** Path following lived only inside the legacy `AISystem`, which skipped
every entity carrying a `BehaviorTreeComponent` — and every enemy prefab carries one. So
`PathfindingSystem` computed A* routes for all of them on a timer and **every result was discarded**.
(`AISystem` has since been deleted; this action is the only path follower left.)
The only unit that ever walked a computed path was the slow test target, the last prefab on the
legacy path: a whole navigation subsystem, its graph and the terrain edge weights were kept
nominally alive by a training dummy.

`LocalAvoidanceSystem` does not make up for it. It slides an entity along an obstacle so it does not
stick, which is not the same as routing around a wall.

Chasers use it; kiters deliberately do not. `KiteAction` and `DodgeAction` are about holding a
distance, and a grid route would fight that.

## Who uses which tree

| Prefab | Tree | Shape |
| --- | --- | --- |
| `ENEMY_zombie_shambler` | `zombie_standard.tree` | paths to the player, flee under 20 HP, investigate |
| `ENEMY_zombie_runner` | `zombie_runner.tree` | paths to the player, flee under 15 HP, investigate, **alerts allies at 400** |
| `ENEMY_zombie_telepath` | `zombie_standard.tree` + `modules/alert_global.tree` | chase, alerts everyone |
| `ENEMY_zombie_shouter` | `zombie_standard.tree` + `modules/alert_los.tree` | chase, alerts what it can see |
| `ENEMY_zombie_marksman_std` | `zombie_marksman.tree` | kite 250–550, shoot, `detectRange` 700 |
| `ENEMY_zombie_sniper` | `zombie_sniper.tree` | kite 600–1200, shoot, `detectRange` 1600 |
| `ENEMY_zombie_dodger` | `zombie_dodger.tree` | strafe at 300, shoot |
| `ENEMY_spider_robot` | `chase_only.tree` | paths to the player; shooting comes from `Decision` |
| `ENEMY_spider_robot_boss` | `spider_robot_boss.tree` | alerts at 1500, melee under 150, shoot to 1000 while pathing, investigates |
| `ENEMY_test_target_slow` | `chase_only.tree` | paths to the player at `baseSpeed` 45 — a target for weapon tests |

`detectRange` must cover the firing band, because `CanSeePlayer` gates the whole combat branch on
it. The marksman inherited 150 from `templates/ai/detection_default.json`, well below its own 250–550
band, and needed an explicit override.

**Every `.tree` file in the repository is now used by a prefab** —
`BehaviorTreeWiringTest.ACCEPTED_ORPHANS` is empty. Three files were orphaned when that check was
written: `zombie_marksman.tree`, `spider_robot_boss.tree` and `zombie_runner.tree`. Keep the list
empty if you can; an entry there means a file that never runs.

The runner is the interesting one of the three. Its own tree was a near-copy of the generic one, so
the obvious move was to delete it — until it turned out to be the only tree that chased correctly,
which is how the bug above was found. It was instead extended into a strict superset of
`zombie_standard.tree`: it keeps `alertAllies`, and gained the `spottedPlayer` broadcast and the
`investigate` branches it lacked. So the runner both calls for help and answers it, which suits the
fastest enemy in the game — at `baseSpeed` 220 it arrives first.

`ENEMY_spider_robot_boss` is worth reading as a worked example of the two rules above. It is a copy
of the ordinary spider — same health, score, atlas and blaster — differing only in its tree, its
`detectRange` and its colour, and even that needed two non-obvious departures from a plain copy:

- it must **not** take the `combat/melee_basic.json` template, because that template carries a
  `Decision` with `MELEE` while the boss tree has its own `melee` node. `MeleeTrait`, which
  `CombatSystem` needs to deal the damage, is therefore declared directly in the prefab.
- `detectRange` had to rise to 1200. The tree shoots out to 1000, and `CanSeePlayer` gates the whole
  combat branch, so with the 150 it inherited from `templates/ai/detection_default.json` the boss would
  never have opened fire.

## AI Ranges

All distance-based AI parameters (like `detectRange`, `range` in `GossipAlliesAction`) are in
**World Units**, not pixels. This ensures consistent behavior regardless of the screen resolution.

- Ensure your assets and game world are consistently scaled using these world units.
