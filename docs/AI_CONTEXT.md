# AI_CONTEXT.md — JGDX-Shooter-Engine

> Wklej ten plik na początku sesji z AI. Następnie dołącz TYLKO kod relevantny do zadania.

## Stack

- **Framework**: LibGDX 1.14.0
- **Język**: Java, Gradle
- **Architektura**: ECS (własna implementacja, nie Ashley)
- **Konfiguracja**: JSON (prefaby) + TOML (engine.toml, rendering.toml)
- **JSON parser**: LibGDX built-in (JsonValue) + Jackson (niektóre komponenty)
- **AI**: GDX AI (steering) + własne Behavior Trees
- **Testy**: JUnit 5, Mockito, AssertJ
- **Package root**: `pl.shooter`

---

## Architektura ECS

### Rdzeń

| Klasa | Rola |
|-------|------|
| `Entity` | Wrapper na `int id` — immutable, equals/hashCode po id |
| `EntityManager` | Rejestr komponentów: `Map<Class, Map<Entity, Component>>` |
| `GameSystem` | Bazowa klasa systemu — ma ref do `EntityManager` |
| `GameContext` | DI container — wszystkie serwisy w jednym miejscu |
| `EventBus` | Komunikacja między systemami przez eventy |
| `EntityFactory` | Tworzy encje z prefabów via `PrefabService` |

### Cykl życia encji
`PrefabService` → ładuje `config.json` z szablonami → `EntityBuilder` → komponenty → `EntityManager`

### Kolejność systemów (game loop)
`InputSystem` → `BehaviorTreeSystem` → `AISystem` → `PathfindingSystem` → `SteeringSystem` → `MovementSystem` → `CollisionSystem` → `LocalAvoidanceSystem` → `CombatSystem` → `ProjectileSystem` → `DamageSystem` → `RenderSystem` → `UISystem` → `SoundSystem`

---

## Kluczowe komponenty

```
TransformComponent   — pozycja (x,y), rotacja
VelocityComponent    — prędkość, maxSpeed
ColliderComponent    — radius, category/mask (bitmaski CollisionLayers)
HealthComponent      — hp, maxHp, bloodColor
WeaponComponent      — stan broni: ammo, fireRate, attackType, timery @JsonIgnore
InventoryComponent   — lista broni, activeWeaponIndex, ammoCounts Map<String,Integer>
AIComponent          — behavior, detectRange, stan AI
BehaviorTreeComponent — treePaths: List<String> (kompozycja drzew)
RendererComponent    — tryb: PROCEDURAL | SPRITE, kolor, rozmiar
AnimationComponent   — stany: IDLE, MOVE, SHOOT, MELEE, DIE, TAUNT
SoundComponent       — mapowanie zdarzeń na ścieżki audio
AttackComponent      — damageMultiplier
ProjectileComponent  — damage, speed, ownerId, friendlyFire, cleanShotOnly
```

### WeaponComponent.AttackType
```java
PROJECTILE  // standardowy pocisk (EntityFactory tworzy encję pocisku)
RAYCAST     // hitscan (np. sniper)
CONTINUOUS  // miotacz płomieni — sustained sound
LIGHTNING   // łańcuch (chainRadius, maxChainTargets)
```

---

## Prefaby — konwencja

### Struktura pliku `config.json`
```json
{
  "version": "1.0.0",
  "type": "WEAPON|ENEMY|PLAYER|PROJECTILE|PICKUP|OBJECT|TRIGGER",
  "templates": ["entities/templates/base/weapon_default.json"],
  "components": {
    "ComponentName": { ...overrides... }
  }
}
```

### Katalogi prefabów
```
assets/entities/prefabs/
  WEAPON_*          — bronie (bor_sniper_rifle, flamethrower, lightning_gun, ...)
  ENEMY_*           — wrogowie (zombie_*, spider_robot, slow_raiden)
  PROJECTILE_*      — pociski (9x19mm, 12gauge, flame, plasma, rocket, ...)
  PICKUP_*          — amunicja i apteczki
  PLAYER_soldier    — gracz
  INTERACTABLE_*    — drzwi, przełączniki
  TRIGGER_*         — strefy wyzwalaczy
  PROP_*            — obiekty scenerii
  NPC_*             — postacie neutralne
```

### Dźwięki broni (konwencja ścieżek)
```
assets/audio/weapons/<weapon_id>/
  attack_1.wav, attack_2.wav   — strzał
  reload_1.wav                 — przeładowanie
  empty_1.wav                  — brak amunicji
  idle_1.wav                   — pętla idle (CONTINUOUS/LIGHTNING)
```
Format: PCM WAV, 16-bit, 44.1 kHz (ffmpeg pipeline)

---

## AI — Behavior Trees

Drzewa w: `assets/entities/ai/*.tree`  
Blackboard lokalny: `AIBlackboard` (per-entity)  
Blackboard globalny: `GlobalBlackboard` (singleton, pozycja gracza, gossip)

### Gossip System
- **Telepatyczny** (`SyncGlobalBlackboardAction`) — globalny, natychmiastowy
- **LoS** (`GossipAlliesAction`) — tylko widzące się jednostki
- Konfiguracja debug w `engine.toml`

### Kluczowe akcje BT
`ChasePlayer`, `WanderAction`, `FleeAction`, `DodgeAction`, `KiteAction`,  
`ShootAction`, `MeleeAction`, `AlertAlliesAction`, `GossipAlliesAction`,  
`InvestigateAction`, `SpottedPlayerAction`, `SyncGlobalBlackboardAction`

### Kluczowe warunki BT
`CanSeePlayer`, `IsHealthLow`, `IsWithinRange`, `HasInvestigationPos`

---

## Kolizje

```java
// CollisionLayers.java — bitmaski
PLAYER, ENEMY, PLAYER_PROJ, ENEMY_PROJ, WALL, PICKUP
```
Pociski mają dynamicznie przypisywane category/mask w momencie spawnu.

---

## Serwisy

| Serwis | Rola |
|--------|------|
| `ConfigService` | Ładuje engine.toml, rendering.toml, gameplay config |
| `PrefabService` | Cache i ładowanie prefabów JSON z szablonami |
| `AssetService` | LibGDX AssetManager — tekstury, atlasy |
| `AudioService` | Wraps `Gdx.audio` — newSound(), zarządzanie instancjami |
| `MapService` | Ładowanie map (TMJ/JSON), V1/V2 |
| `SaveService` | Snapshoty stanu gry (EntitySnapshot) |
| `NarrativeService` | Dialogi, I18n |

---

## Eventy (EventBus)

```
ShootEvent, ReloadEvent, HitEvent, HitNotificationEvent
DamageRequest, RaycastEvent, SustainedSoundEvent
TriggerEvent, InteractionEvent, PickupEvent
MapCompletedEvent, TauntEvent, ScoreEvent, TerrainChangeEvent
```

---

## Mapa — GameMap interface

```java
boolean isWalkable(int tileX, int tileY);
boolean isAreaWalkable(float worldX, float worldY, float radius);
int getWidthInTiles(); int getHeightInTiles();
float getTileSize();
```
Implementacje: `TiledGameMap`, `StaticMap`, `ProceduralMap`, `TestingMap`

---

## Renderer

```java
// CharacterRenderer — dwa tryby:
PROCEDURAL   // rysowanie prymitywami (ShapeRenderer)
SPRITE       // TextureRegion z atlasu
```
`CharacterRendererFactory` wybiera tryb na podstawie `RendererComponent`.  
HitFlash, damage numbers, muzzle flash — wbudowane w `RenderSystem`.

---

## Otwarte zadania (Etap 12) — do realizacji

- [ ] Podkładany ładunek wybuchowy (nowy typ broni)
- [ ] Wyrzutnia granatów (odbijające się, wybuch 2-3s)
- [ ] Mina przeciwpiechotna (nowy typ encji)
- [ ] Gossip System — weryfikacja na mapach `gossip_test_los`, `gossip_test_telepath`
- [ ] Konfigurowalny HUD (`hud-layout.json`)
- [ ] System teł animowanych (Parallax/Edge backgrounds)
- [ ] Rozbudowa pogody / cykl dzień-noc
- [ ] Inventory UI (konfigurowalny JSON)
- [ ] AI: Cover-based, Area Denial Avoidance, Squad Tactics
- [ ] Statystyki po mapie/grze, tabela wyników
