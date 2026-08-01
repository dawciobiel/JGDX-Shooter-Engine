# Architektura Zasobów i Konfiguracji

Dokument opisuje realną strukturę katalogów zasobów oraz system konfiguracji
silnika JGDX-Shooter-Engine — zgodnie z kodem (`ConfigService`, `ConfigLoader`,
`AssetService`, `engine.toml`).

## 1. Struktura katalogów `assets/`

Wszystkie zasoby i konfiguracje są **wewnętrzne** (ładowane przez
`Gdx.files.internal` z katalogu `assets/`). Nie istnieje zewnętrzny katalog
`config/` ani `assets/global/`.

```text
assets/
├── audio/                  # Dźwięki i muzyka (ambience, music, sfx, entities)
├── data/
│   ├── configs/            # Konfiguracje silnika i gry (TOML + JSON)
│   │   ├── engine.toml     # Ścieżki, role encji, debug, wydajność, combat
│   │   ├── rendering.toml  # Renderowanie (rozmiar, ambient, HUD, kursor)
│   │   ├── physics.toml    # Fizyka / kolizje
│   │   ├── input.toml      # Mapowanie akcji użytkownika
│   │   ├── input.json      # Domyślne mapowanie akcji
│   │   ├── game.json       # Reguły rozgrywki (patrz 5.1)
│   │   ├── session.toml    # Konfiguracja gracza / sesji
│   │   └── hud-layout.json # Układ elementów HUD
│   ├── dialogues/          # Dialogi
│   ├── fonts/              # Czcionki (Noto_Sans, Roboto)
│   ├── materials/          # Definicje materiałów
│   ├── particles/          # Definicje cząsteczek
│   ├── prefabs/            # Dane pomocnicze prefabów
│   └── textures/           # Tekstury (entities, environment, particles, weapons)
├── dev/                    # Zasoby deweloperskie / testowe
├── entities/
│   ├── prefabs/            # Prefaby encji (WEAPON_*, ENEMY_*, PLAYER_*, ...)
│   ├── templates/          # Szablony kompozycyjne (base, stats, visuals, ai)
│   └── ai/                 # Drzewa zachowań (*.tree)
├── lang/                   # Lokalizacja (i18n)
├── shaders/                # Shadery GLSL
├── ui/                     # Zasoby HUD / UI (ikony, celowniki)
└── world/
    ├── maps/               # Mapy (patrz architektura-map.md)
    └── tilesets/           # Współdzielone tilesety (city.png, city.tsx)
```

> Runtime'owe prefaby encji leżą w `assets/entities/prefabs/`, a nie w
> `assets/data/prefabs/`.

## 2. Standard plików (Data Versioning)

Pliki konfiguracyjne i dane używają koperty wersjonującej (SemVer):

```json
{ "version": "1.0.0", "data": { "param1": "value", "param2": 123 } }
```

- `version` — wersja schematu danych (np. `"1.0.0"`, `"2.0.0"`).
- `data` — właściwa treść. `ConfigService` czyta zawartość spod klucza `data`,
  a gdy go brak — traktuje strukturę jako płaską (dopuszczalne w formatach
  v2+). W plikach TOML odpowiednikiem jest sekcja `[data]`
  (np. `engine.toml`).

## 3. Ładowanie konfiguracji

Konfiguracją zarządza `ConfigService` — fasada nad `ConfigLoader`,
`ConfigRegistry`, `EntityBuilderRegistry` i `AssetLoader`. `ConfigLoader`
dobiera parser po rozszerzeniu pliku (`JsonConfigParser` /
`TomlConfigParser`) i wczytuje plik przez `Gdx.files.internal("assets/" +
ścieżka)`. Sekcje `[data]` walidowane są przez `ConfigValidator`.

Wszystkie konfiguracje silnika i gry znajdują się w `assets/data/configs/`:

| Plik                      | Zawartość                                                                        |
| :------------------------ | :------------------------------------------------------------------------------- |
| `engine.toml`             | `[data.paths]`, `[data.debug]`, `[data.performance]`, `[data.combat]`, `rendererMode` |
| `rendering.toml`          | Rozdzielczość, kolor ambient, HUD, kursor                                        |
| `physics.toml`            | Parametry fizyki / kolizji                                                       |
| `input.toml` / `input.json` | Mapowanie akcji (użytkownika / domyślne)                                       |
| `game.json`               | Reguły rozgrywki (patrz 5.1)                                                     |
| `session.toml`            | Konfiguracja gracza                                                              |
| `hud-layout.json`         | Układ elementów HUD                                                              |
| `audio.toml`              | Względna głośność rodzajów dźwięku (`[data.weights]`)                            |

### Schemat i model dla każdego pliku

Każdy plik ma schemat JSON w `docs/schemas/` i klasę modelu, która go czyta.
Parytetu pilnuje `ConfigSchemaParityTest` — w obie strony, plus sprawdzenie, że
**każdy** plik z tego katalogu jest w tabeli. Bez tego ostatniego nowy config
wchodzi bez schematu i nikt tego nie widzi: dokładnie tak stało się z
`audio.toml`.

| Plik | Schemat | Model | Opakowanie |
| :--- | :--- | :--- | :--- |
| `engine.toml` | `engine_config.schema.json` | `EngineConfig` | `[data]` |
| `rendering.toml` | `rendering.schema.json` | `RenderingConfig` | brak — sekcje na wierzchu |
| `physics.toml` | `physics.schema.json` | `PhysicsConfig` | `[data]` |
| `audio.toml` | `audio.schema.json` | `AudioConfig` | `[data]` |
| `input.toml` | `input.schema.json` | `InputConfig` | `[data]` |
| `input.json` | `input.schema.json` | `InputConfig` | `data` |
| `session.toml` | `session.schema.json` | `PlayerConfig` | brak; **nie ma też `version`** |
| `game.json` | `gameplay_config.schema.json` | `GameplayConfig` | `data` |
| `hud-layout.json` | `hud-layout.schema.json` | `HUDLayoutConfig` | brak |

Uwaga na `version`: wszystkie pliki mają `"1.0.0"` jako **łańcuch** i tak samo
deklarują to specyfikacje w `ConfigValidator`, więc wartość dochodzi do modelu
nietknięta. Do 2026-08-01 było inaczej — `spec.define("version", 1)` deklarował
liczbę, więc `correct()` podmieniał łańcuch na `1`, zanim Jackson go zobaczył.
Sprawdzone po naprawie: `version=1.0.0` z pliku, `width=1920`, `fullscreen=true`.
Pola nie czyta dziś żaden kod.

> **Trzeci kontrakt, niezależny od schematów.** Dla plików TOML `ConfigValidator`
> trzyma specyfikacje NightConfig, a ich `correct()` **usuwa klucze, których
> spec nie deklaruje**. Te specyfikacje są mocno niekompletne i dwie luki są
> działającymi błędami — opis z dowodami w [tasks.md](tasks.md). Schemat JSON
> tego nie wyłapie, bo opisuje kształt pliku, a nie to, co przeżyje `correct()`.

Konfiguracja mapy jest osobna i leży przy samej mapie:
`assets/world/maps/<id>/data/config.json` (model `MapMetadata`).

### `engine.toml` → `[data.paths]`

- **paths**: `assetsRoot="assets"`, `entities="entities"`, `world="world"`,
  `ui="ui"`, `audio="audio"`, `shaders="shaders"`, `fonts="fonts"`,
  `configs="data/configs"`.

> **Usunięte 2026-08-01: `[data.entityRoles]`.** Sekcja mapowała rolę encji na
> podkatalog (`ENEMY → enemies`), z którego `PrefabService` składał ścieżkę
> `assets/entities/<rola>/<nazwa>/data/config.json`. Ani te katalogi, ani taka
> nazwa pliku nigdy nie istniały — prefaby leżą w jednym katalogu
> `assets/entities/prefabs/<nazwa>/config.json`. Gałąź była **nieosiągalna**,
> bo wszystkie odwołania kończą się na `.json`; sprawdzone eksperymentem.
> Rolę encji deklaruje pole `type` w samym prefabie, a grupowanie w listingach
> daje prefiks nazwy — podkatalogi nie wnosiłyby nic poza drugim źródłem prawdy.

## 4. Rozwiązywanie zasobów binarnych (AssetService)

**Jedna reguła:** odwołanie do assetu w konfiguracji jest **pełną ścieżką od
korzenia repozytorium**, zaczynającą się od `assets/`. `AssetService.resolvePath`
sprawdza wyłącznie, czy plik istnieje — ścieżki relatywnej nie naprawia, tylko
loguje ostrzeżenie i zwraca `null`.

Do 2026-08-01 były trzy reguły, różniące się tym, jaki prefiks zgadywały:
`resolvePath` próbował wartości i `assets/` + wartość, `resolveUIAsset` doklejał
`assets/ui/`, a `resolveByConfigKey` wybierał katalog z tabeli kluczowanej nazwą
pola JSON. Skutek: nie dało się przeczytać odwołania, nie wiedząc, pod jakim
kluczem stoi, a połowa wołających nosiła własne awaryjne doklejki `"icons/" +`.
Wszystkie 104 odwołania relatywne zostały przepisane na pełne ścieżki, dwa
resolvery usunięte, a `AssetReferenceConsistencyTest.everyAssetReferenceIsAFullPath`
wywala build przy pierwszym nawrocie.

**Ta sama reguła obowiązuje ścieżki do configów** — `templates`, prefaby, mapy.
Do 2026-08-01 `ConfigLoader` przyjmował wartość jak jest albo doklejał `assets/`,
więc obie formy były poprawne i obie występowały: 280 odwołań krótkich wobec
dziewięciu długich, bez sposobu odróżnienia, która była zamierzona. Dziś
`ConfigLoader` **odrzuca** ścieżkę relatywną i loguje błąd.

Odwołania do prefabów siedzą w trzech miejscach i wszystkie trzy są objęte:
wartości w JSON-ie, **klucze** w JSON-ie (loadouty map mają ścieżki jako klucze
mapy amunicji) oraz właściwości obiektów w plikach **`.tmx`**. Nie dotyczy to
atrybutów `source=` w `.tmx` — te wskazują tilesety względem samego pliku mapy
i rozwiązuje je loader Tiled.

Zostaje też `resolveAudioPath(nazwa, kategoria, mapId)` — ale on nie rozwiązuje
odwołań z configu, tylko **składa** nazwy zaszyte w kodzie (domyślny strzał,
`pickup`, `explosion`).

## 5. Korzyści

1. **Modular Content**: mapy nie przechowują logiki, a jedynie dane o układzie
   świata (Tiled) i metadane (`config.json`).
2. **Robust Data**: koperta `version` / `data` pozwala bezpiecznie rozwijać
   formaty plików.
3. **Convention over Configuration**: stałe kategorie ścieżek (`entities/`,
   `world/`, `ui/`, `audio/`) upraszczają rozwiązywanie zasobów.

### 5.1 Główne parametry rozgrywki (`game.json`)

Wszystkie pola żyją pod kluczem `data`. Poniżej pełny katalog; wartości domyślne
pochodzą z modelu `GameplayConfig` (i można je nadpisać w `game.json`).

#### Wyświetlanie / HUD

- `showUnitNames` (boolean): pokazuj nazwy jednostek nad postaciami.
- `showPlayerName` (boolean): pokazuj nazwę gracza.
- `showProjectileNames` (boolean): pokazuj nazwy pocisków (diagnostyka).
- `showProjectileHealthBars` (boolean): paski życia pocisków (diagnostyka).
- `showHealthBars` (boolean): paski życia jednostek.
- `showDamageNumbers` (boolean): pływające liczby obrażeń przy trafieniu.
- `damageNumberCooldown` (number, sekundy): minimalny odstęp między liczbami
  obrażeń na tej samej jednostce.

#### Efekty

- `enableHitFlash` (boolean): błysk trafionej jednostki.
- `enableCameraShake` (boolean): trzęsienie kamery (strzały/wybuchy).

#### Walka i AI

- `friendlyFire` (boolean): czy pociski i ataki wręcz zadają obrażenia
  jednostkom z tej samej frakcji (np. AI → AI).
- `cleanShotOnly` (boolean): jeśli `true`, AI sprawdza linię ognia przed
  strzałem — nie odda strzału, gdy na drodze jest ściana lub sojusznik.
- `difficulty` (enum: `EASY` / `NORMAL` / `HARD` / `NIGHTMARE`): poziom trudności.
- `multiKillThreshold` (integer): liczba szybkich zabójstw uruchamiająca
  komunikat multi-kill.
- `multiKillWindow` (number, sekundy): okno czasowe liczenia serii zabójstw.

#### Ekwipunek

- `autoEquipOnPickup` (boolean): podniesiona z ziemi broń staje się od razu
  aktywną bronią gracza.

#### Punktacja

- `defaultKillScore` (integer, domyślnie `100`): punkty za zabicie wroga, który
  **nie** ma komponentu `ScoreValue` (wartość bazowa/fallback). Punktacja
  **per typ wroga**: komponent `ScoreValue` w prefabie wroga
  (`"ScoreValue": { "value": 300 }`) nadpisuje tę wartość dla danego typu.
- `scoreOnHit` (boolean, domyślnie `true`): czy trafienie wroga (nie tylko
  zabicie) dodaje punkty. Zależne od gry — można wyłączyć w `game.json`.
- `hitScore` (integer, domyślnie `10`): punkty za pojedyncze trafienie **wroga**
  (encji z `AIComponent`), gdy `scoreOnHit` jest włączone. Trafienia w niszczalne
  obiekty/propy nie punktują.
- `showScorePopup` (boolean, domyślnie `true`): czy przy zabiciu pokazać pływający
  „+punkty" (niebieski) nad ofiarą.

Wynik jest **per sesja**: przenosi się między mapami (nośnik w `GameStateManager`,
bo `GameContext`/`EntityManager` są tworzone od nowa na każdą mapę) i resetuje się
przy starcie nowej gry oraz restarcie po śmierci. Save/load zachowuje wynik
(`ScoreComponent` jest serializowany).

#### Drop lootu przez wrogów

- `enemyLootDrop` (boolean, domyślnie `true`): globalny włącznik dropu lootu
  przez wrogów zabitych przez gracza.
- `enemyDropChance` (number 0–1, domyślnie `0.25`): szansa, że zabójstwo
  upuści amunicję (ścieżka domyślna, gdy wróg nie ma nadpisania `LootDrop`).
- `healthDropChance` (number 0–1, domyślnie `0.1`): szansa, że zabójstwo
  upuści pickup zdrowia (`healthPickup`). Sprawdzana **przed** dropem amunicji,
  więc jedno zabójstwo daje najwyżej jeden pickup.
- `healthPickup` (string): ścieżka prefaba pickupa zdrowia dla ścieżki
  `healthDropChance` (domyślnie `entities/prefabs/PICKUP_health/config.json`).
- `ammoPickups` (obiekt: `ammoId` → ścieżka prefaba `PICKUP_`): mapowanie typu
  amunicji broni gracza na prefab pickupa dla ścieżki domyślnej. Bronie, których
  `ammoId` nie ma tu wpisu, nie dropią amunicji.

Nadpisanie **per-typ-wroga** deklaruje się nie w `game.json`, lecz komponentem
`LootDrop` w prefabie wroga (`"LootDrop": { "prefab": "...", "chance": ... }`) —
ma pierwszeństwo nad ścieżką domyślną i dropi wskazany pickup zamiast amunicji.

#### Tryb fal (survival)

- `waveMode` (boolean, domyślnie `false`): włącza `WaveSystem` — cykliczny spawn
  fal wrogów wokół gracza. Scoring działa niezależnie od tego trybu.
- `spawnInterval` (number, sekundy): bazowy odstęp między spawnami; skracany wraz
  z numerem fali.
- `maxEnemiesBase` (integer): bazowy limit jednoczesnych wrogów; rośnie z numerem fali.
- `killsPerWave` (integer): liczba spawnów potrzebnych do przejścia do kolejnej fali.
- `enemyPool` (lista ścieżek prefabów/postaci): typy wrogów losowane przy spawnie fal.
