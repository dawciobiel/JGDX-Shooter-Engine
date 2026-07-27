# JGDX-Shooter-Engine

A modular 2D top-down shooter engine built with **Java 21** and **LibGDX 1.14.2**. Designed around a custom ECS architecture,
fully data-driven entity configuration, and an advanced AI system with Behavior Trees.

> Aesthetic: neon cyberpunk / Tron-inspired. Genre: top-down shooter.

---

## Features

### Core Architecture

- **Custom ECS** — pure separation of data (Components) and logic (Systems); no Ashley dependency
- **Data-driven entities** — all enemies, weapons, pickups, and props defined in JSON prefabs with template inheritance
- **Event-driven communication** — decoupled systems via central `EventBus`
- **`GameContext` DI container** — single dependency injection point across all systems

### Combat & Weapons

- 12+ weapon types: pistol, shotgun, assault rifle, sniper, railgun, plasma gun, bazooka, flamethrower, lightning gun, knife, machete
- Four attack modes: `PROJECTILE`, `RAYCAST`, `CONTINUOUS`, `LIGHTNING` (chain between targets)
- Configurable spread, recoil, fire rate, reload time, muzzle flash, camera shake
- Collision bitmask filtering — player/enemy projectiles don't collide with each other
- `friendlyFire` flag and `cleanShotOnly` (AI checks line-of-fire before shooting)
- Dynamic muzzle flash attached to character with rotation/offset support
- Sound debouncing (reload, empty magazine spam prevention)

### AI System

- **Behavior Trees** — composable `.tree` files, multiple trees per entity via `treePaths`
- **Dual Blackboard**: per-entity `AIBlackboard` + global `GlobalBlackboard`
- **Gossip System**: telepathic (global) and LoS-based (visual) player position sharing between AI units
- Steering behaviors via GDX AI: chase, flee, kite, dodge, wander, investigate
- Dynamic HP-based behavior switching (flee / berserk below 20% HP)
- Squad Tactics foundation — `AlertAlliesAction`, `GossipAlliesAction`

### Rendering

- Dual renderer: `PROCEDURAL` (ShapeRenderer primitives) and `SPRITE` (TextureAtlas)
- Z-ordering, layered rendering
- Hit flash, damage numbers (color/scale relative to target HP), blood decals
- Configurable crosshair (size and color in `rendering.toml`)
- Camera shake (`CameraShakeComponent`) on shots and damage
- FreeType font rendering with Polish diacritics support (Noto Sans)

### World & Maps

- Tiled map support — `.tmx` (Tiled Map Editor) + `config.json` (custom map parameters)
- `GameMap` interface with walkability and area checks — implementations: `TiledGameMap`, `StaticMap`, `ProceduralMap`, `TestingMap`
- Trigger system: music, SFX, messages, zone exits, custom events
- Ambient soundscape — looping and randomized background audio per map

### Progression & Meta

- Save/Load system (`SaveService` with `EntitySnapshot`)
- Player stats: kills, deaths, accuracy
- Boss entities with unique scale and attack patterns (`ENEMY_spider_robot`)
- Dialogue system with NPC interaction, player choices, per-map font config
- Spawner and wave system

---

## Tech Stack

| Layer     | Library                                      |
| --------- | -------------------------------------------- |
| Framework | LibGDX 1.14.2 (core, LWJGL3, AI, FreeType)   |
| Language  | Java 21                                      |
| Build     | Gradle (Kotlin DSL)                          |
| Config    | night-config (TOML), Jackson Databind (JSON) |
| Logging   | SLF4J + Logback (colored, leveled)           |
| Testing   | JUnit 6, Mockito 5.11, AssertJ               |

---

## Project Structure

```text
src/main/java/pl/shooter/
├── engine/
│   ├── ai/
│   │   ├── btree/          # Behavior Trees, Blackboard, actions, conditions
│   │   └── pathfinding/    # A*, NavigationGraph, EntityAwareGraph
│   ├── assets/             # AssetService, AudioService, PreloadService
│   ├── config/             # ConfigService, PrefabService, loaders, models
│   ├── context/            # GameContext (DI container)
│   ├── ecs/
│   │   ├── components/     # All ECS components
│   │   └── systems/        # All ECS systems (~35 systems)
│   ├── events/             # EventBus + all event types
│   ├── graphics/           # CharacterRenderer (Procedural/Sprite)
│   ├── narrative/          # DialogueService, I18nService
│   ├── save/               # SaveService, EntitySnapshot
│   └── world/              # GameMap, MapService, Tile, Tiled/TMJ loaders
└── game/
    ├── ShooterGame.java
    ├── DesktopLauncher.java
    └── states/             # LoadingState, MenuState, PlayState, PauseState

assets/
├── entities/
│   ├── prefabs/            # WEAPON_*, ENEMY_*, PLAYER_*, PROJECTILE_*, ...
│   ├── templates/          # Reusable JSON templates (base, stats, visuals, ai)
│   └── ai/                 # Behavior Tree definitions (*.tree)
├── audio/weapons/          # PCM WAV 16-bit 44.1kHz per weapon
└── world/maps/             # TMX maps + per-map assets
```

---

## Getting Started

### Prerequisites

- Java 21+
- Gradle (wrapper included)

### Run

```bash
./gradlew run
```

### Test

```bash
./gradlew test
```

---

## Documentation

Detailed docs in [`docs/`](docs/):

- [`documentation-ecs.md`](docs/documentation-ecs.md) — ECS architecture
- [`behavior-trees.md`](docs/behavior-trees.md) — AI Behavior Tree system
- [`system-broni.md`](docs/system-broni.md) — Weapon system
- [`architektura-kolizji.md`](docs/architektura-kolizji.md) — Collision layers & bitmasks
- [`architektura-map.md`](docs/architektura-map.md) — Map system
- [`testing-guide.md`](docs/testing-guide.md) — Test strategy
- [`architektura-zasobow-i-konfiguracji-prefaby.md`](docs/architektura-zasobow-i-konfiguracji-prefaby.md) — Prefab & template system

---

## License

See [LICENSE](LICENSE).
