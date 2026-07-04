# Architecture

## Overview

2D top-down shooter engine, Java 21 + LibGDX. Custom ECS (not Ashley)

- data-driven JSON prefabs + Behavior Tree AI.

## Core Systems

### ECS

- Entity: opaque ID, no logic
- Component: pure data (record/POJO)
- System: logic, iterates component sets
  performance / integracja z prefab inheritance / cokolwiek było realnym powodem]
- [uzasadnienie custom vs Ashley — 1-2 zdania: kontrola nad query
  performance / integracja z prefab inheritance / cokolwiek było realnym powodem]

### Prefab System

- JSON-based, template inheritance (parent/child override rules)
- Location: `assets/entities/prefabs/`
- Loading: PrefabService — [eager/lazy, cache strategy]
- Schema: [link do JSON schema albo przykładowy prefab]

### AI — Behavior Tree

- Dual Blackboard: [local per-entity] + [shared/global]
- Gossip mechanics: [jednym zdaniem mechanizm propagacji info między agentami]
- Node types supported: Sequence, Selector, [custom nodes...]

### Weapon System

- 12+ typów, 4 attack modes: PROJECTILE, RAYCAST, CONTINUOUS, LIGHTNING
- Dispatch: [jak attack mode mapuje się na implementację — strategy pattern? enum switch?]
- Config: JSON per-weapon, `assets/entities/prefabs/WEAPON_*/`

### Rendering

- Dual renderer: ShapeRenderer (procedural) + SpriteBatch (sprite-based)
- Selection strategy: [per-entity flag? per-asset-availability fallback?]
- Render order / layering: [z-index strategy]

### Services (DI or manual wiring?)

| Service       | Responsibility           |
| ------------- | ------------------------ |
| ConfigService | ...                      |
| PrefabService | ...                      |
| AudioService  | ...                      |
| MapService    | .tmx + config.json merge |
| SaveService   | ...                      |

### Maps

- Format: Tiled `.tmx` + custom `config.json` (co dokładnie jest w config.json
  czego nie ma w tmx — to jest kluczowe do udokumentowania, bo to niestandardowe)

## Data Flow

[diagram lub opis: input → ECS update loop → render loop,
gdzie AI/physics/collision się wpinają w game loop]

## Memory Model

- Heap: ZGC, Xms512m/Xmx2g
- Native memory dominant cost: OpenGL textures, LWJGL buffers (poza JVM heap)
- Practical minimum: ~380-420MB/map, peak ~464MB podczas przejść

## Testing Strategy

- JUnit 5 + Mockito + AssertJ
- Coverage target: 70%+ core modules
- Priorytet: physics, collision, entity lifecycle, pathfinding, state transitions

## Build & CI

- Gradle Shadow plugin → fat JAR
- GitHub Actions: test (JUnit + test-reporter) → build (shadowJar), gated
