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

> **`assets/world/maps/template/` nie jest mapą**, tylko katalogiem-wzorcem
> do kopiowania przy zakładaniu nowej mapy — ma `data/config.json`, ale nie ma
> `map.tmx`. Dlatego `MapService.getAvailableMaps()` go pomija: warunkiem wejścia
> na listę jest istnienie `data/map.tmx` albo `data/map.json`. Realnych map jest
> piętnaście.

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
  - `comp.*` — per-instancyjne override'y komponentów (patrz niżej),
  - dowolne dodatkowe właściwości (kopiowane do `EntityEntry.properties`).
- **Warstwę obiektów o nazwie `walls`** — prostokąty blokujące ruch;
  `TiledGameMap` mapuje je na kafle i trzyma w cache przestrzennym.
- **Warstwę obiektów o nazwie `terrain`** (opcjonalną) — rodzaj nawierzchni,
  patrz niżej.

### Warstwa `terrain` — rodzaj nawierzchni

Opcjonalna warstwa **obiektów** (nie kafelków), zbudowana tak samo jak `walls`:
prostokąty, z których każdy nosi klasę Tiled (`type`) z nazwą typu terenu.
Jedna kałuża to jeden prostokąt, a nie malowanie kafel po kaflu.

```xml
<objectgroup id="4" name="terrain">
 <object id="38" name="mud_puddle" type="MUD" x="352" y="992" width="160" height="96"/>
 <object id="39" name="water_pool" type="WATER" x="576" y="992" width="160" height="96"/>
</objectgroup>
```

Dostępne typy i ich mnożniki prędkości pochodzą z enuma `Tile`:

| Typ | Mnożnik | Uwagi |
| :--- | ---: | :--- |
| `GROUND` | 1.0 | domyślny grunt |
| `WALL` | 0.0 | ściany deklaruje się w warstwie `walls`, nie tutaj |
| `MUD` | 0.5 | |
| `WATER` | 0.3 | |
| `METAL` | 1.0 | brak spowolnienia, ale osobny typ dla dźwięku |
| `FIRE` | 0.8 | obrażenia od ognia to osobny, niezrobiony temat |

Zasady:

- **Poza prostokątami `getTile` zwraca `null`**, nie `GROUND`. `MapSystem` czyta
  `null` jako „brak terenu" i stosuje mnożnik 1.0. Wypełnianie siatki `GROUND`
  powodowałoby publikowanie `TerrainChangeEvent` przy każdym przejściu krawędzi
  kałuży w obie strony.
- **Nieznana nazwa typu jest pomijana z ostrzeżeniem**, a nie wywala mapy —
  literówka kosztuje jedną kałużę.
- Mnożnik trafia do `VelocityComponent.terrainMultiplier`, a stąd do
  `MovementSystem` i `LocalAvoidanceSystem`, więc **zwalnia realnie**. Ten sam
  mnożnik waży krawędzie w `NavigationGraph`, więc AI zaczyna omijać błoto.
- Wejście i wyjście publikuje `TerrainChangeEvent` (tylko dla gracza) i loguje
  się na poziomie `DEBUG` — to jedyny sposób, by zobaczyć zmianę bez nagrań
  ambientu, których jeszcze nie ma.

Mapa bez tej warstwy działa jak dotąd — czternaście z piętnastu map jej nie ma.
Przykład do skopiowania jest w `spawning_test`.

### Role encji

`role` mapuje się na `EntityRole`: `PLAYER`, `ENEMY`, `NEUTRAL`, `OBJECT`,
`AMMUNITION`, `PROJECTILE`, `WEAPON`, `PICKUP`. Dodatkowo obsługiwana jest
wartość specjalna `SPAWNER`.

- `PLAYER` → `EntityFactory.createPlayer(...)` z ekwipunkiem startowym
  pobranym z `config.json`.
- `SPAWNER` → encja ze `SpawnerComponent`; właściwości obiektu:
  `type`, `interval`, `maxActive`, `totalToSpawn`, `minWave`,
  `requiresSighting`, `enemyPool` (lista prefabów rozdzielona przecinkami).
- pozostałe role → `EntityFactory.instantiate(role, prefab, x, y, overrides)`.

### Per-instancyjne override'y komponentów (`comp.*`)

Prefab opisuje **typ** encji, więc zmiana w nim dotyczy wszystkich jej
egzemplarzy. Aby zmienić pojedynczą jednostkę postawioną na mapie
(„ten konkretny zombie dropi apteczkę"), dodaje się do obiektu w Tiled
właściwości z prefiksem `comp.`:

```text
comp.<Komponent>.<pole>[.<pole zagnieżdżone>...] = wartość
```

`<Komponent>` to alias zarejestrowany w `PrefabService`
(np. `Health`, `LootDrop`, `AI`, `Renderer`) — ten sam, którego używa się
w sekcji `components` prefabu.

Przykład obiektu w `map.tmx`:

```xml
<object id="21" name="zombie_boss" type="spawn" x="608" y="549" width="64" height="64">
 <properties>
  <property name="prefab" value="entities/prefabs/ENEMY_zombie_dodger/config.json"/>
  <property name="role" value="ENEMY"/>
  <property name="comp.Health.hp" type="float" value="250"/>
  <property name="comp.Health.maxHp" type="float" value="250"/>
  <property name="comp.LootDrop.prefab" value="entities/prefabs/PICKUP_medkit_std/config.json"/>
  <property name="comp.LootDrop.chance" type="float" value="0.5"/>
 </properties>
</object>
```

Zasady:

- **Deep merge na wierzch prefabu** — nadpisywane są tylko wypisane pola;
  reszta komponentu (i pozostałe komponenty) pochodzi z prefabu. Reguły
  scalania są identyczne jak przy kompozycji szablonów: mapy scalane
  głęboko, listy i wartości proste nadpisywane w całości
  (`PrefabService.withOverrides`).
- **Można dodać komponent, którego prefab nie ma** — jak `LootDrop`
  w przykładzie wyżej.
- **Właściwość bez pola** (`comp.Obstacle`) dodaje komponent z wartościami
  domyślnymi; wartość właściwości jest wtedy ignorowana.
- **Usunięcie komponentu nie jest wspierane** — override potrafi tylko
  dodać lub zmienić dane.
- Override'y są scalane **przed** zbudowaniem komponentów, więc widzą je
  też etapy `postProcess` (np. tworzenie renderera z `Renderer`).
- Typy właściwości Tiled (`int`, `float`, `bool`, string) są mapowane przez
  Jackson na pola komponentu; niedopasowany typ kończy się błędem w logu
  i pominięciem komponentu.
- Nieznany alias komponentu jest logowany jako ostrzeżenie
  (`Unknown component alias`) i pomijany.
- **`SPAWNER` ich nie obsługuje** — spawner tworzy jednostki w runtime
  z własnej puli prefabów, więc `comp.*` na obiekcie spawnera jest
  ignorowane (z ostrzeżeniem w logu).

Parsowanie realizuje `ComponentOverrideParser` (płaskie właściwości Tiled →
zagnieżdżona mapa), wynik trafia do `EntityEntry.componentOverrides`,
a stamtąd przez `EntityFactory.instantiate(...)` / `ConfigService.get(...)`
do `PrefabEntityBuilder`. Override'y zapisują się do save'ów normalnie —
`SaveService` serializuje faktyczne instancje komponentów, nie prefab.

---

## 3. `config.json` — metadane mapy (`MapMetadata`, v2.0.0)

Plik JSON dostarcza dane silnikowe, których Tiled nie potrafi wyrazić.
Deserializowany jest do `MapMetadata` (nieznane pola są ignorowane).

> **Wspierany jest wyłącznie format 2.x.** Silnik nie ma ścieżki wczytywania
> starszych wersji: `MapData.legacyConfig` został usunięty, gdy okazało się, że
> nigdy nie był ustawiany (kod czytający go był nieosiągalny). Starszy kształt
> `config.json` nie wczyta się więc do niczego. `version` jest **wymagane**
> i walidowane wzorcem `^2\.[0-9]+\.[0-9]+$` w
> [map.schema.json](schemas/map.schema.json).
>
> `MapConfig` / `MapConfig.LevelSettings` przetrwały wyłącznie jako struktura
> transportowa: `MapService` przepisuje `characterPrefab` i `startingEquipment`
> z metadanych 2.x do `LevelSettings`, żeby podać je spawnerowi encji. To nie jest
> drugi format konfiguracji i nic go nie deserializuje z pliku.

### `displayName` i `description` są widoczne dla gracza

Te dwa pola nie są komentarzem dla twórcy mapy — pokazują się w **dwóch
miejscach**, więc warto je pisać jak tekst do przeczytania:

- **ekran wyboru mapy** (`MenuState`) — nazwa, rozmiar i opis w panelu
  szczegółów,
- **ekran ładowania** (`LoadingState`) — nazwa pod napisem `LOADING...`
  i opis pod nią, zawijany.

Oba czytają je przez `MapService.getMapInfo(mapId)`, które sięga do
`data/config.json` raz i cache'uje wynik.

Praktyczne konsekwencje:

- **Puste `displayName` daje w interfejsie surowy identyfikator katalogu.**
  Fallback jest w `getMapInfo`, więc mapa się wczyta — po prostu zamiast tytułu
  zobaczysz `weather_rain_night_test`.
- **Opis jest zawijany na sztywnej szerokości.** Najdłuższy dzisiejszy ma 193
  znaki i mieści się w dwóch liniach; coś znacznie dłuższego zepchnie pasek
  postępu w dół ekranu. `MapDisplayDetailsTest` pilnuje obu pól oraz górnej
  granicy długości.
- Pusty opis zostawia na ekranie ładowania puste miejsce (a nie
  `"(no description)"`, jak w panelu szczegółów) — celowo, żeby nie pisać linijki
  o niczym.

### Które mapy są wczytywane widać w logu

`MapService.loadMap` loguje na poziomie `DEBUG` nazwę katalogu, ścieżkę folderu
i ścieżkę `.tmx` **przed** wczytaniem, a po wczytaniu `displayName` i liczbę
encji. Pierwsza linia jest przed, nie po, celowo: przeżywa wyjątek z
`TiledMapLoader` i wskazuje mapę, która go wywołała.

```text
DEBUG engine - Loading map: folder 'spawning_test', path 'assets/world/maps/spawning_test', tmx 'assets/world/maps/spawning_test/data/map.tmx'
DEBUG engine - Loaded map 'spawning_test': displayName 'Spawning ENEMY units Test Map', 8 entities
```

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

Schemat konfiguracji: [schemas/map.schema.json](schemas/map.schema.json)
(pokrywa wszystkie sekcje `config.json` mapy).

Sekcje:

- `render` — `ambientColor` (r/g/b/a + `brightness`), `lightingEnabled`,
  `shadowsEnabled`.
  - `ambientColor` — bazowa barwa światła otoczenia dla tej mapy. Ma
    pierwszeństwo nad globalnym `[screen.ambientColor]` z
    `assets/data/configs/rendering.toml`, które zostaje jako wartość zapasowa
    dla map bez metadanych. Rozstrzyga to `AmbientSettings.from(...)`, a wynik
    trafia do `LightSystem`. `brightness` mnoży kanał alfa przekazywany do
    shadera (`lighting.frag`), więc obniżenie go przyciemnia całą scenę.
  - `lightingEnabled` — przy `false` `PlayState` w ogóle nie tworzy
    `LightSystem`, a `RenderSystem` rysuje scenę bez passu światła: `ambientColor`
    i światła punktowe (`Light`) nie mają wtedy żadnego wpływu, a mapa jest
    w pełnej jasności.
  - `dayNight` — cykl dnia i nocy: `enabled`, `dayLengthSeconds`, `startTime`
    oraz `keyframes` (klatki kluczowe mnożące bazowy `ambientColor`). Domyślnie
    wyłączony; szczegóły i przykłady w
    [system-cyklu-dnia-i-nocy.md](system-cyklu-dnia-i-nocy.md).
  - `weather` — efekty pogodowe: `type` (`NONE`, `RAIN`, `SNOW`, `FOG`),
    `intensity`, `windX`/`windY`, `maxParticles`, `fog` (barwa i gęstość
    zamglenia) oraz `audio` (pętla dźwiękowa i jej głośność; grzmoty przez
    `audio.soundscape.randomEvents`). Domyślnie `NONE`; opady rysują się w buforze sceny (noc je
    przyciemnia), mgła po passie światła. Szczegóły w
    [system-pogody.md](system-pogody.md).
  - `shadowsEnabled` — **pole jeszcze nieobsługiwane w kodzie** (brak systemu
    cieni); ustawienie go nic nie zmienia. Patrz `known-issues.md`.
- `audio` — `backgroundMusic`, `ambientSounds` oraz `soundscape`
  (`loops` — pętle tła; `randomEvents` — losowe zdarzenia z polami
  `minInterval` / `maxInterval` / `volume`). Obsługiwane przez
  `AmbientSoundSystem`.
  - `backgroundMusic` startuje **przy wczytaniu mapy** i jest zapętlony przez cały
    czas jej trwania — bez wchodzenia w strefę wyzwalacza. Głośność to
    `musicVolume × masterVolume` z `session.toml`. `null` oznacza ciszę i zatrzymuje
    też muzykę z poprzedniej mapy. Wyzwalacz `MUSIC_PLAY` pozostaje osobną,
    strefową drogą do muzyki i jest niezależny od tego pola.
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
