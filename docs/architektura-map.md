# Architektura Systemu Map (Tiled + Data-Driven)

Dokument opisuje sposób definiowania poziomów w silniku JGDX-Shooter-Engine.
Każda mapa to samodzielny pakiet zasobów w katalogu
`assets/world/maps/<map_name>/`. Format mapy opiera się na **Tiled**
(`map.tmx`, XML) uzupełnionym o silnikowy plik `config.json`.

> Stan zgodny z kodem: `MapService`, `TiledMapLoader`, `MapData`,
> `MapMetadata`, `TiledGameMap`. Renderowaniem i kolizjami warstw kafelkowych
> zajmuje się natywny `TiledMapRenderer` z LibGDX.

---

## 1. Struktura katalogu mapy

Wymagane są tylko dwa pliki, w podkatalogu `data/`:

```text
assets/world/maps/<map_name>/
├── data/
│   ├── map.tmx        # Mapa Tiled (warstwy kafelków + warstwa obiektów "entities")
│   └── config.json    # Metadane silnikowe (MapMetadata, version 2.0.0)
├── audio/             # (opcjonalnie) dźwięki specyficzne dla mapy
├── backgrounds/       # (opcjonalnie) tła / parallax
├── nav/               # (opcjonalnie) dane nawigacyjne
├── scripts/           # (opcjonalnie) skrypty mapy
└── tilesets/          # (opcjonalnie) tileset lokalny mapy
```

Tilesety mogą być lokalne (`.../tilesets/`) albo współdzielone w
`assets/world/tilesets/` (np. `city.png` + `city.tsx`). Najprostsze mapy
zawierają wyłącznie `data/map.tmx` + `data/config.json`
(np. `map_rotation_to_Mars`); mapy rozbudowane dokładają własne katalogi
`audio/`, `backgrounds/`, `nav/`, `scripts/`, `tilesets/`
(np. `spawning_test`).

---

## 2. `map.tmx` — geometria i encje

Plik `.tmx` (XML z edytora Tiled) dostarcza:

- **Warstwy kafelków** — renderowane i sprawdzane pod kątem kolizji przez
  `TiledMapRenderer` / `TiledGameMap`.
- **Warstwę obiektów o nazwie `entities`** — `TiledMapLoader` czyta z niej
  prostokątne obiekty (`RectangleMapObject`) i buduje listę encji do
  zespawnowania. Pozycja i rozmiar (`x`, `y`, `width`, `height`) pochodzą
  wprost z prostokąta w Tiled, a właściwości obiektu to:
  - `role` — rola encji (patrz niżej),
  - `prefab` — ścieżka do prefabu (`entities/prefabs/.../config.json`),
  - dowolne dodatkowe właściwości (kopiowane do `EntityEntry.properties`).

### Role encji

`role` mapuje się na `EntityRole`: `PLAYER`, `ENEMY`, `NEUTRAL`, `OBJECT`,
`AMMUNITION`, `PROJECTILE`, `WEAPON`, `PICKUP`. Dodatkowo obsługiwana jest
wartość specjalna `SPAWNER`.

- `PLAYER` → `EntityFactory.createPlayer(...)` z ekwipunkiem startowym
  pobranym z `config.json`.
- `SPAWNER` → encja ze `SpawnerComponent`; właściwości obiektu:
  `type`, `interval`, `maxActive`, `totalToSpawn`, `minWave`,
  `requiresSighting`, `enemyPool` (lista prefabów rozdzielona przecinkami).
- pozostałe role → `EntityFactory.instantiate(role, prefab, x, y)`.

---

## 3. `config.json` — metadane mapy (`MapMetadata`, v2.0.0)

Plik JSON dostarcza dane silnikowe, których Tiled nie potrafi wyrazić.
Deserializowany jest do `MapMetadata` (nieznane pola są ignorowane).

```json
{
  "version": "2.0.0",
  "mapId": "sniper_test",
  "displayName": "Sniper AI Test Map",
  "description": "A controlled environment for testing Sniper AI Behavior.",
  "render": {
    "ambientColor": { "r": 1.0, "g": 1.0, "b": 1.0, "a": 1.0, "brightness": 1.0 },
    "lightingEnabled": true,
    "shadowsEnabled": false
  },
  "audio": {
    "backgroundMusic": null,
    "ambientSounds": [],
    "soundscape": { "loops": [], "randomEvents": [] }
  },
  "gameplay": {
    "maxPlayers": 1,
    "characterPrefab": "entities/prefabs/PLAYER_soldier/config.json",
    "startingEquipment": {
      "weapons": ["entities/prefabs/WEAPON_fb_msbs_grot/config.json"],
      "ammo": { "entities/prefabs/PICKUP_9mm_std/config.json": 200 }
    }
  }
}
```

Sekcje:

- `render` — `ambientColor` (r/g/b/a + `brightness`), `lightingEnabled`,
  `shadowsEnabled`.
- `audio` — `backgroundMusic`, `ambientSounds` oraz `soundscape`
  (`loops` — pętle tła; `randomEvents` — losowe zdarzenia z polami
  `minInterval` / `maxInterval` / `volume`). Obsługiwane przez
  `AmbientSoundSystem`.
- `gameplay` — `maxPlayers`, `characterPrefab`, `startingEquipment`
  (`weapons`, `ammo`).
- `completion` — warunek ukończenia mapy (strefa wyjścia → następna mapa);
  patrz `system-map-completion.md`.

> Uwaga: `config.json` może zawierać blok `scripts` (`init`, `onUpdate`) —
> jest on obecnie zarezerwowany i ignorowany przez loader.

---

## 4. Ładowanie mapy (LoadingState → PlayState)

Zmiana mapy przechodzi przez `LoadingState`, który buduje `GameContext`,
wczytuje mapę i przekazuje sterowanie do `PlayState`:

```java
gsm.setAbsoluteState(new LoadingState(gsm, "sniper_test"));
```

Przebieg:

1. `MapService.loadMap(mapId)` → `TiledMapLoader.load(...)` zwraca `MapData`
   (`tiledMap`, `metadata`, lista `entities`).
2. `PlayState.initializeSystems(...)` rejestruje systemy ECS.
3. `MapService.spawnEntities(mapData)` → `TiledMapLoader.spawnEntities(...)`
   tworzy encje z warstwy `entities`.

`MenuState` odkrywa mapy dynamicznie: `MapService.getAvailableMaps()` skanuje
`assets/world/maps/` w poszukiwaniu katalogów zawierających `data/map.tmx`
(lub `data/map.json`).

---

## 5. Rozwiązywanie ścieżek zasobów (AssetService)

`AssetService` stosuje kaskadę „map-local → współdzielone → globalne"
(konwencja ponad konfiguracją). Kolejne warstwy:

1. **Map-local**: `world/maps/<id>/local/entities/<id>/<type>/<file>`
2. **Współdzielona encja**: `assets/entities/<id>/<type>/<file>`
3. **Wspólne dla świata**: `world/<type>/common/<file>`
4. **Globalne**: kategorie `ui/`, `audio/` itd.

Zasoby audio: `audio/<kategoria>/maps/<mapId>/<file>` → fallback
`audio/<kategoria>/global/<file>`. Pola konfiguracji broni/dźwięków
(`shootSound`, `reloadSound`, `crosshairPath`, `iconPath`, …) rozwiązuje
`resolveByConfigKey` na podstawie mapy `KEY_TO_CATEGORY`.

Katalogi bazowe pochodzą z `engine.toml` (`[data.paths]`):
`assetsRoot="assets"`, `entities="entities"`, `world="world"`, `ui="ui"`,
`audio="audio"`, `shaders="shaders"`, `fonts="fonts"`,
`configs="data/configs"`.

---

## 6. Triggery na mapie

Triggery to encje z `TriggerComponent`, umieszczane przez prefaby `TRIGGER_*`
(np. `TRIGGER_music_on`, `TRIGGER_message_std`, `TRIGGER_exit_zone_to_mars`).
Obsługą zajmuje się `TriggerSystem`. Typy (`TriggerComponent.TriggerType`):

| Typ            | Opis                                                        |
| :------------- | :---------------------------------------------------------- |
| `AMBIENT_PLAY` | Uruchamia pętlę / dźwięk tła                                |
| `AMBIENT_STOP` | Zatrzymuje dźwięki tła                                      |
| `MUSIC_PLAY`   | Uruchamia / zmienia muzykę                                  |
| `MUSIC_STOP`   | Zatrzymuje muzykę                                           |
| `MESSAGE`      | Wyświetla komunikat na ekranie                              |
| `TRAP`         | Aktywuje pułapkę                                            |
| `ZONE_ENTER`   | Wejście do strefy (zdarzenie strefowe)                      |
| `EXIT_ZONE`    | Strefa wyjścia z mapy (przejście do kolejnego poziomu)      |

Dodatkowe pola `TriggerComponent`: `value` (np. nazwa pliku audio lub
identyfikator), `oneShot`, `isLooping` (domyślnie `true`), `volume`
(domyślnie `0.7`).
