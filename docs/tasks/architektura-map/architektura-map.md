# Architektura map v2 — propozycja

## Skalowalny projekt struktury — dopasowany pod użycie Tiled Map Editor, LibGDX i przyszły pipeline (editor → runtime → build).

---

# 1. Główna filozofia (ważniejsze niż sama struktura)

Podział, który robisz, jest dobry — trzeba go tylko sformalizować:

### ✔️ Dwa poziomy assetów:

* **global/** → współdzielone (reuse, cache, deduplikacja)
* **maps/<map>/** → lokalne (override + specyficzne)

### ✔️ Każda mapa = *self-contained unit*

Mapa powinna dać się:

* spakować do `.zip`
* wczytać niezależnie
* przenieść między projektami

---

# 2. Docelowa struktura (propozycja)

## 🔝 ROOT

```text
assets/
├── global/
├── maps/
└── dev/               # tylko debug / testy
```

---

## 🌍 GLOBAL (uporządkowanie — lekki refactor)

```text
assets/global/
├── audio/
├── textures/
├── materials/
├── shaders/
├── particles/
├── fonts/
├── prefabs/
├── tilesets/          # ⬅️ NOWE (ważne pod Tiled)
├── config/
└── ui/
```

### 🔥 Nowość: `tilesets/`

```text
tilesets/
├── city/
│   ├── city.tsx
│   ├── city.png
│   └── city.normal.png (opcjonalnie)
```

➡️ Tiled używa `.tsx` → trzymaj to globalnie jeśli reuse

---

# 3. STRUKTURA POJEDYNCZEJ MAPY

## 📁 `assets/maps/<map_name>/`

```text
rocket_test/
├── map.tmj                 # główny plik Tiled (JSON)
├── map.meta.json           # Twoje rozszerzenia (engine-specific)
├── preview.png             # miniatura (menu wyboru mapy)
│
├── nav/                    # AI / pathfinding
│   └── navmesh.bin
│
├── scripts/                # przyszłościowo (triggery, eventy)
│   └── init.lua
│
├── local/                  # override / prywatne assety
│   ├── textures/
│   ├── audio/
│   └── tilesets/
│
└── build/                  # GENERATED (ignorowane w git)
    ├── map.bin
    └── lightmap.bin
```

---

# 4. Kluczowe pliki

## 🗺️ `map.tmj` (Tiled)

* warstwy
* tilemapa
* obiekty (spawn, trigger)
* referencje do tilesetów

👉 NIE EDYTUJ ręcznie

---

## ⚙️ `map.meta.json` (Twoje rozszerzenie)

To jest bardzo ważne — oddzielasz engine od Tiled.

```json
{
  "version": 1,
  "mapId": "rocket_test",

  "render": {
    "lighting": true,
    "shadows": false
  },

  "audio": {
    "music": "global/audio/music/combat_01.ogg",
    "ambience": [
      "global/audio/ambience/city_loop.ogg"
    ]
  },

  "gameplay": {
    "maxPlayers": 4,
    "spawnLogic": "deathmatch"
  }
}
```

➡️ Tiled nie jest do tego — nie mieszaj tego do `.tmj`

---

## 🖼️ `preview.png`

* 256x256 lub 512x512
* UI menu

---

## 🧠 `nav/`

* generowane (A*)
* może być:

    * grid
    * navmesh

---

## 📜 `scripts/` (opcjonalne, ale przyszłościowe)

* eventy mapy
* spawn wave
* scripted events

---

# 5. LOCAL vs GLOBAL (ważna zasada)

## ✔️ Global (default)

```text
global/textures/environment/city/tileset.png
```

## ✔️ Local override

```text
maps/rocket_test/local/textures/environment/city/tileset.png
```

## ✔️ Loader:

```java
if (exists(local))
    use(local)
else
    use(global)
```

➡️ daje:

* modding
* override bez duplikacji

---

# 6. Tilesety (Tiled integration)

## Opcja A (REKOMENDOWANA)

Tileset globalny:

```text
global/tilesets/city/city.tsx
```

Mapa:

```json
"tilesets": [
  { "source": "../../global/tilesets/city/city.tsx" }
]
```

---

## Opcja B (lokalny tileset)

```text
maps/rocket_test/local/tilesets/custom.tsx
```

👉 używaj tylko gdy:

* mapa ma unikalny styl

---

# 7. Warstwy w Tiled (standard który warto przyjąć)

```text
layers:
- ground
- decals
- collision
- objects
- lighting (opcjonalnie)
```

---

## Obiekty (Tiled object layer)

Nazewnictwo:

| typ         | przykład            |
| ----------- | ------------------- |
| spawn       | `spawn_player`      |
| enemy spawn | `spawn_enemy`       |
| trigger     | `trigger_explosion` |
| loot        | `spawn_ammo`        |

---

# 8. Pipeline (bardzo ważne)

Docelowo:

```text
Tiled (.tmj)
   ↓
Importer (Java)
   ↓
map.bin (twój format)
   ↓
Runtime (szybkie ładowanie)
```

---

# 9. Czego NIE robić

❌ Nie mieszaj:

* configu gry do `.tmj`
* logiki do Tiled properties (na dużą skalę)

❌ Nie trzymaj:

* ogromnych tilesetów lokalnie jeśli są globalne

❌ Nie używaj:

* JSON jako finalnego runtime formatu (wolny)

---

# 10. Minimalna wersja (jeśli chcesz prostotę)

```text
rocket_test/
├── map.tmj
├── map.meta.json
└── preview.png
```

To już wystarczy na start.

---

# 11. Podsumowanie

Twoja struktura była dobra koncepcyjnie — po poprawkach masz:

* modularność
* kompatybilność z Tiled
* gotowość pod editor
* pipeline pod produkcję

---
