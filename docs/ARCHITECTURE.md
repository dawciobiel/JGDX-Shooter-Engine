# Architecture

## Overview

2D top-down shooter engine, Java 21 + LibGDX 1.14.2. A custom, hand-rolled ECS
(not Ashley), data-driven JSON prefabs with template inheritance, and
Behavior-Tree AI built on GDX-AI.

Package split:

- `pl.shooter.engine` — reusable, game-agnostic engine
- `pl.shooter.game` — game entry point and state machine

Services are wired manually (plain constructor injection) and bundled into a
single `GameContext` holder that is handed to states and systems.

## Core Systems

### ECS

- **Entity** — an opaque `int` id wrapped in an immutable `Entity`
  (equals/hashCode by id). No logic, no component references.
- **Component** (`pl.shooter.engine.ecs.Component`) — base type for pure data
  (POJOs); 47 concrete components, incl. an `ecs.components.ai` sub-package.
- **System** (`GameSystem`) — abstract base holding an `EntityManager` ref;
  implements `update(deltaTime)`, optionally `dispose()` / `resize()`.
  37 systems total.
- **EntityManager** — the registry. Storage is a nested map
  `Map<Integer entityId, Map<Class<? extends Component>, Component>>` plus a
  `Set<Entity>`. Ids come from an `AtomicInteger` starting at 1;
  `restoreEntity(id)` / `setNextEntityId(id)` exist for save-load.
- **Queries** — `getEntitiesWithComponents(Class...)` is a **linear scan** over
  all entities calling `hasComponent` for each. There is no archetype/bitset
  indexing and no query caching.
- **Engine** — orchestrator owning the `EntityManager`, `EventBus` and an
  ordered `List<GameSystem>`. `addSystem` appends; `update` iterates systems
  **in registration order**, timing each with `System.nanoTime()` for the
  in-engine profiler (`getPerformanceData`). When a dialogue is active, `update`
  skips every system except `UISystem`, `RenderSystem` and `DialogueInputSystem`
  (pause gating).

**Why custom, not Ashley:** the engine deliberately ships a minimal ECS with no
third-party ECS dependency. Component storage is plain `HashMap`s and queries
are linear scans — simple and dependency-free, at the cost of O(entities ×
components) per query with no caching. This is adequate for the entity counts
the engine targets and keeps the data model transparent for the JSON-prefab
loader (component-class ↔ alias mapping, see below).

### Prefab System

- JSON-based, resolved and cached by `PrefabService`.
- **Location:** `assets/entities/prefabs/<PREFIX>_<name>/config.json` — one flat
  directory for every role; the `PREFIX_` in the name is what groups them, and the
  role is declared inside the file as `type`. References are written as full paths
  ending in `.json`, which is how all of them are written today. A bare directory
  name also resolves, to that same one location.
  *Removed 2026-08-01: an `entityRoles` table in `engine.toml` that composed
  `assets/entities/<role-dir>/<name>/data/config.json`. Neither the role
  directories nor that filename ever existed, and no reference reached the branch.*
- **Two composition mechanisms**, merged in this order:
  1. `parent` — legacy single-parent inheritance
  2. `templates` — modern list-based composition
     (`assets/entities/templates/…`)
  3. the prefab's own `components` on top
  Merging is a recursive **deep merge** (`mergePrefabs` / `deepMerge`): nested
  maps merge key-by-key; for lists, primitives, or type mismatches the overlay
  wins.
- **Loading strategy:** lazy, on first `getPrefab(prefabId)`. The
  fully-merged prefab is cached in an in-memory `prefabCache` (`HashMap`).
  A `ThreadLocal` loading stack detects and rejects circular dependencies.
- **Component registry:** `PrefabService` maps JSON component aliases (e.g.
  `"Health"`, `"Weapon"`, `"BehaviorTree"`) to component classes
  (~35 defaults registered in `registerDefaultComponents`). This is how JSON
  component names bind to Java types.
- **Actual entity construction** goes through `ConfigService.get(path)` →
  `ConfigRegistry` → `EntityBuilderRegistry` (`PrefabEntityBuilder` per role) →
  components created in the `EntityManager`; referenced assets are enqueued
  `LAZY` via `AssetLoader`. `EntityFactory.instantiate` wraps this, sets the
  spawn transform, and records the source prefab on dropped/ground weapons.
- **Schema:** `docs/schemas/entity.schema.json` (plus `weapon`, `ammo`,
  `projectile`, `character` schemas). Example prefabs live under
  `assets/entities/prefabs/`. The component block lives in that file under
  `definitions/components` and is `$ref`-ed by
  `docs/schemas/entity_template.schema.json`, which covers the fragments in
  `assets/entities/templates/**` — those carry no top-level `type`, so the prefab
  schema alone rejects them instead of checking them. Both contracts are enforced
  by tests rather than by a validator: `EntitySchemaParityTest` ties the schema to
  the registered components, `EntityAssetSchemaTest` ties every prefab and
  template to the schema. The per-role schemas (`weapon`, `ammo`, `projectile`,
  `character`) fix the expected `type` and `$ref` the same shared definition — they
  hold no component list of their own.

### AI — Behavior Tree

- **Engine:** GDX-AI's `BehaviorTreeParser<AIBlackboard>` parses `.tree` text
  files from `assets/entities/ai/`.
- **Composition:** `BehaviorTreeComponent.treePaths` is a list. Each path is
  parsed into a sub-tree and every sub-tree's root is added as a child of one
  root `Selector`, so multiple `.tree` files compose into a single tree
  (evaluated as fallbacks, first to last). Initialization is lazy in
  `BehaviorTreeSystem.update`; on parse failure the paths are cleared to avoid
  re-trying every frame. Each frame the tree is `step()`-ed and the entity is
  faced along its velocity.
- **Node types:** standard GDX-AI branches/decorators (`Selector`, `Sequence`,
  `Parallel`, `Invert`, `Repeat`, …) referenced from the `.tree` files, plus
  the engine's **custom leaf tasks**:
  - Actions (`ai.btree.actions`): `ChasePlayer`, `WanderAction`, `FleeAction`,
    `DodgeAction`, `KiteAction`, `ShootAction`, `MeleeAction`,
    `InvestigateAction`, `SpottedPlayerAction`, `AlertAlliesAction`,
    `GossipAlliesAction`, `SyncGlobalBlackboardAction`
  - Conditions (`ai.btree.conditions`): `CanSeePlayer`, `IsHealthLow`,
    `IsWithinRange`, `HasInvestigationPos`
- **Dual Blackboard:**
  - `AIBlackboard` — per-entity, passed to every task. Holds `entity`,
    `entityManager`, `eventBus`, `map`, current `target`, `lastSeenTargetTime`,
    `investigationPos`, and a reference to the global board.
  - `GlobalBlackboard` — process-wide singleton backed by a
    `ConcurrentHashMap`; shared keys such as `player_last_pos` and
    `player_spotted_time`.
- **Gossip mechanics:** AI units share the player's last-known position through
  the global board. `SyncGlobalBlackboardAction` is *telepathic* (writes/reads
  the global board instantly, engine-wide); `GossipAlliesAction` /
  `AlertAlliesAction` are *line-of-sight* based (propagate only to allies that
  can see the sender). Steering, navigation and decisions are handled by
  `AISystem`, `SteeringSystem`, `PathfindingSystem` (A* over a
  `NavigationGraph` / `EntityAwareGraph`) and `DecisionSystem`.

### Weapon System

- Fully config-driven via `WeaponComponent` (attack type, `fireRate`, magazine,
  `reloadTime`, `spread`, `maxRange`, `chainRadius`/`maxChainTargets`,
  `beamWidth`, `fireModes` map, `muzzleOffset`, camera-shake, sounds,
  `isSustained`, `autoReload`, …). 12+ weapons under
  `assets/entities/prefabs/WEAPON_*/`.
- **Dispatch is event-driven + an enum switch**, not a strategy-object
  hierarchy:
  1. `IntentComponent` (`wantsToShoot` / `wantsToReload` / `wantsToMelee` +
     `targetX/Y`) is set by `InputSystem` (player) or the AI
     (`DecisionSystem` / BT actions).
  2. `CombatSystem.update` consumes intents, enforces fire-rate / magazine /
     reload timers and debounced empty-clicks, then publishes a `ShootEvent`.
  3. `CombatSystem.handleShoot` switches on `weapon.attackType`:
     - `PROJECTILE` → `fireProjectile`: spawns a projectile entity via
       `EntityFactory.createProjectile` (+ muzzle flash, camera shake).
     - `RAYCAST` → `fireRaycast`: stepped hitscan against the map and colliders,
       applies a `DamageRequest`, publishes a `RaycastEvent` for the beam
       visual.
     - `LIGHTNING` → `fireLightning`: raycast to the primary target, then chains
       to the nearest valid, line-of-sight-clear targets within `chainRadius`
       up to `maxChainTargets`.
     - `CONTINUOUS` → no-op in the shoot handler. Sustained-fire audio is driven
       independently by the `isSustained` flag and `SustainedSoundEvent`.
- **Damage:** raycast/lightning add a `DamageRequest` component to the victim;
  projectiles produce one on collision (`CollisionSystem`). `DamageSystem`
  applies damage and triggers death, blood decals and floating damage numbers.
- **Collision filtering** uses bitmasks (`CollisionLayers`: `PLAYER`, `ENEMY`,
  `PLAYER_PROJ`, `ENEMY_PROJ`, `WALL`, `PICKUP`). A projectile's category/mask
  is assigned at spawn: player projectiles hit `WALL | ENEMY`, enemy projectiles
  hit `WALL | PLAYER` — so friendly projectiles never collide with each other.

### Rendering

- **Dual renderer, per entity.** `RendererComponent.mode` selects
  `PROCEDURAL` (`ProceduralCharacterRenderer`, `ShapeRenderer` primitives) or
  `SPRITE` (`SpriteCharacterRenderer`, `TextureAtlas` region).
- **Selection strategy** (`CharacterRendererFactory.create`): a global
  `engineConfig.rendererMode` override, if set, wins; otherwise the per-entity
  `RendererComponent.mode` is used; `debug.forceRendererMode` overrides
  everything (debug switch).
- **Render order / layering:** there is **no per-entity z-sort**. `RenderSystem`
  runs a fixed multi-pass pipeline into an offscreen FBO (`sceneFbo`), then
  composites it through `LightSystem` in `renderFinalPass`. Pass order:
  1. map — `TiledMapRenderer` (`JsonMap` exists but is never instantiated)
  2. decals (blood, bullet holes) — filled shapes
  3. primitive + procedural-hybrid entities + health bars — filled shapes
  4. raycast beams — lines
  5. textured + animated + sprite-hybrid entities + damage numbers + unit
     names — `SpriteBatch`
  6. raycast sprites
  7. environmental layers (precipitation) — screen space, `EnvironmentLayer`
  then the lighting composite, the fog overlay (after the composite, so night
  does not extinguish haze) and finally debug overlays (paths, hitboxes,
  enemy sight). Per-entity `ADDITIVE` blend is supported in the hybrid pass.
  With `render.lightingEnabled: false` no `LightSystem` exists and the
  composite is skipped — the scene reaches the screen unmodulated.
- Four render-component families coexist: `TextureComponent` (static),
  `AnimationComponent` (state-based animation), `ObjectRendererComponent`
  (procedural primitives — particles, muzzle flash, sparks) and
  `RendererComponent` (the hybrid character renderer).

### Services

Wiring is manual; every service is constructed once and exposed as a public
field on `GameContext`.

| Service            | Responsibility                                                                                                                                         |
| ------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `ConfigService`    | Facade over `ConfigLoader` / `ConfigRegistry` / `EntityBuilderRegistry` / `AssetLoader`. Loads TOML (NightConfig) + JSON (Jackson) configs wrapped under a `data` key, validated by `ConfigValidator` specs; `get(path)` builds entities from prefab configs, `loadAssetConfig(path, Class)` maps a config file to a POJO. Caches core config objects. |
| `PrefabService`    | Loads and merges prefabs (templates + parent inheritance), caches merged prefabs, owns the component-alias registry.                                    |
| `AssetService`     | Wraps LibGDX `AssetManager` (textures, atlases, fonts) and does category-based path resolution (`resolvePath(path, category)`). `PreloadService` handles eager preloads. |
| `AudioService`     | Wraps `Gdx.audio` — `Sound`/`Music` creation and instance management, including sustained/looping playback.                                            |
| `MapService`       | Loads Tiled maps (`TiledMapLoader`), spawns map entities, enumerates maps under `assets/world/maps`, and caches `MapInfo` for the menu. (`MapServiceV2` is the V2 loader path; `MapService` already routes everything through the Tiled/V2 loader.) |
| `SaveService`      | Snapshots entity state (`EntitySnapshot` / `SaveSnapshot`) to `saves/` and restores it (via `EntityManager.restoreEntity` / `setNextEntityId`).        |
| `NarrativeService` | Dialogues (`DialogueService`) + internationalization (`I18nService`).                                                                                  |
| `EventBus`         | Publish/subscribe messaging between systems (22 event types).                                                                                          |
| `EntityFactory`    | Creates entities from prefabs (via `ConfigService`/`PrefabService`); also spawns projectiles, muzzle flashes, decals, damage indicators and explosions.|

### Maps

- **Format:** Tiled `.tmx` (XML) + a sibling `data/config.json`. Layout:
  `assets/world/maps/<mapId>/data/{map.tmx, config.json}` (plus optional per-map
  `audio/`, `backgrounds/`, `nav/`, `scripts/`, `tilesets/`).
- **TMX holds** the tile layers (rendered and collision-checked via
  `TiledMapRenderer`) and an **object layer named `entities`** whose rectangle
  objects carry `role` + `prefab` (and arbitrary properties, e.g. spawner
  `type` / `interval` / `enemyPool`). `TiledMapLoader` parses these into
  `MapConfig.EntityEntry` records that `EntityFactory` then spawns.
- **`config.json` (deserialized to `MapMetadata`, `version 2.0.0`) holds the
  engine-side data Tiled can't express:**
  - `displayName`, `description`
  - `render`: `ambientColor` (+ `brightness`), `lightingEnabled`,
    `shadowsEnabled`, `dayNight` (cycle: `dayLengthSeconds`, `startTime`,
    ambient `keyframes`), `weather` (`type`, `intensity`, wind, `maxParticles`,
    `fog`, `audio`). `ambientColor` wins over the global
    `[screen.ambientColor]` in `rendering.toml`; `AmbientSettings` resolves the
    two. `shadowsEnabled` is not implemented.
  - `audio`: `backgroundMusic`, `ambientSounds`, and a `soundscape`
    (looping + randomized ambient events). `backgroundMusic` starts on map load and
    loops, needing no trigger zone, at `musicVolume * masterVolume`; the `MUSIC_PLAY`
    trigger stays a separate, zone-based route to music.
  - `gameplay`: `maxPlayers`, `characterPrefab`, `startingEquipment`
    (`weapons` + `ammo`)
  - `completion`: exit-zone id → next map
  **Only the 2.x metadata format is supported.** There is no legacy loading path:
  `MapData.legacyConfig` was removed once it turned out to be write-never/read-only
  dead code, so an older `config.json` shape does not load — it validates against
  nothing and reaches no consumer. `MapConfig` survives solely as a transport
  struct: `MapService` copies `characterPrefab` and `startingEquipment` out of the
  2.x metadata into `MapConfig.LevelSettings` for the entity spawner.
- **`GameMap` interface:** `isWalkable(tileX, tileY)`,
  `isAreaWalkable(worldX, worldY, radius)`, `getTile(x, y)`,
  `getSpeedMultiplier(x, y)`, tile dimensions, `getTileSize()`.
  Implementations: `TiledGameMap`, `StaticMap`, `ProceduralMap`, `TestingMap`.
  The last two were one-line stubs in `TiledGameMap` until 2026-08-01, so terrain
  had no effect on any real map; they now read the optional `terrain` object layer
  (see `docs/architektura-map.md`). `getSpeedMultiplier` also weights edges in
  `NavigationGraph`, so AI paths avoid slow ground.

## Data Flow

**Startup.** `DesktopLauncher` → `ShooterGame.create` builds a
`GameStateManager`, reads `engine.toml`'s `debug.startMap`, and pushes either
`LoadingState(startMap)` or `MenuState`. `LoadingState` assembles the
`GameContext` (services, configs, `Engine`), loads the map
(`MapService.loadMap` → `TiledMapLoader`), and pushes `PlayState`.
`PlayState.initializeSystems` constructs and registers all systems on the
`Engine` in a fixed order, then calls `MapService.spawnEntities`.

**Per frame.** `ShooterGame.render` → `gsm.update(dt)` + `gsm.render()`.
`PlayState.update` handles pause / quick-save / quick-load input, then calls
`Engine.update(dt)`, which runs every system **in registration order**
(skipping most while a dialogue pause is active). Systems communicate only by
mutating components and via the `EventBus`.

**Actual per-frame system order** (as registered in `PlayState`, which *is* the
execution order):

```text
(TimeOfDay) → (Weather) → Dialogue → DialogueInput → Input → Pathfinding → AI →
Steering →
Combat → Projectile → Detonation → BehaviorTree → Decal → ParticleUpdate →
Attachment → Pushing → Interaction → ItemPickup → Map → LocalAvoidance →
Movement → Trigger → HitNotification → Decision → Collision → Burning →
Damage → PlayerStats → Sound → AmbientSound → MultiKill → Animation →
Spawning → Wave → (MapCompletion) → Render → UI
```

Rendering (`RenderSystem`) and HUD (`UISystem`) run last;
`MapCompletionSystem` is registered only when the map defines an exit zone.
`TimeOfDaySystem` is registered only when the map enables `render.dayNight`
with at least one keyframe — it advances the time of day and pushes the ambient
colour into `LightSystem` before the render pass reads it. `WeatherSystem` is
registered only when the map declares a `render.weather.type` other than `NONE`;
it simulates the precipitation pool and the fog overlay that `RenderSystem`
draws.

## Memory Model

- GC: Generational ZGC (`-XX:+UseZGC -XX:+ZGenerational`), tiered JIT.
- Heap: `-Xms512m` / `-Xmx2g` (set in the `run` task in `build.gradle.kts`).
- The dominant cost is native memory (OpenGL textures, LWJGL buffers), outside
  the JVM heap.
- Observed footprint: ~380–420 MB per map, peaking ~464 MB during transitions.
- Hot-path discipline: avoid per-frame allocations and streams in
  `update()`/`render()`; reuse objects and cache values (see the project rules).
  - **Scratch-object pattern**: systems on hot paths keep pre-allocated scratch
    fields and reuse them instead of allocating per event. Canonical example:
    `CombatSystem` reuses `muzzleScratch` / `hitPointScratch` /
    `lightningHitScratch` across shots — `getMuzzleWorldPos` fills and returns a
    shared `Vector2`, and the lightning hit-set is `clear()`-ed rather than
    re-`new`-ed each shot. **Invariant**: this is only safe because a system's
    logic runs single-threaded and non-reentrantly within one event dispatch
    (`handleShoot` handles exactly one shot per `ShootEvent`). A scratch field
    must not be retained across dispatches nor shared between two overlapping
    operations; breaking that (re-entrant firing, or storing the returned
    `Vector2`) makes concurrent shots corrupt each other's state.

## Testing Strategy

- JUnit 5 (`junit-bom 5.11.4`) + Mockito 5.15.2, run on the JUnit Platform.
- Tests mirror the production package layout under `src/test/java/pl/shooter`.
- Priority areas: physics/movement, collision, entity lifecycle, pathfinding,
  and AI state transitions.
- No coverage gate is configured in the build (no JaCoCo); coverage is a
  practice, not an enforced threshold.

## Build & CI

- Gradle (Kotlin DSL), Java 21 toolchain.
- Packaging: Shadow plugin (`shadowJar` → `JGDX-Shooter-Engine.jar`); a
  `packageDistTar` task bundles the fat JAR + `assets/` + `scripts/` + README +
  LICENSE into a `TAR.GZ`.
- CI: GitHub Actions (`.github/workflows/tests.yml`) on push / PR to
  `main`/`master`. A `test` job runs `./gradlew test` and publishes a JUnit
  report (`dorny/test-reporter`); a `build` job (gated on `test`) runs
  `./gradlew shadowJar` and uploads the JAR as an artifact.
