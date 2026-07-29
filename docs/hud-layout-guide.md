# Przewodnik Konfiguracji HUD (hud-layout.json)

## Przegląd

System konfigurowalnego HUD pozwala na definiowanie układu interfejsu użytkownika za pomocą plików
JSON zamiast sztywnych pozycji w kodzie. Umożliwia to łatwe dostosowywanie HUD dla różnych map i
trybów gry bez modyfikacji kodu źródłowego.

## Lokalizacja Plików

- **Globalna konfiguracja**: `assets/data/configs/hud-layout.json` - domyślny layout dla wszystkich map
- **Konfiguracja mapy**: `assets/world/maps/map_name/data/hud-layout.json` - layout specyficzny dla mapy (nadpisuje globalny)

## Hierarchia Ładowania

1. Sprawdź `assets/world/maps/current_map/data/hud-layout.json`
2. Jeśli nie istnieje, użyj `assets/data/configs/hud-layout.json`
3. Jeśli nie istnieje, użyj domyślnego layoutu zakodowanego w kodzie (fallback)

## Struktura Pliku JSON

```json
{
  "version": "1.0.0",
  "messageBackdrop": {
    "enabled": true,
    "color": "#000000",
    "opacity": 0.6
  },
  "layout": {
    "elements": [
      // Elementy HUD
    ]
  }
}
```

### `messageBackdrop` (przyciemnienie pod komunikatem)

Opcjonalna sekcja sterująca **przyciemnieniem całego ekranu** rysowanym pod
**trwałymi** komunikatami środkowymi (podsumowanie po mapie, „GAME OVER") —
komunikaty krótkie (np. „GAME SAVED", multikill) nie są przyciemniane.

- `enabled` (boolean, domyślnie `true`): włącza/wyłącza przyciemnienie.
- `color` (hex, domyślnie `#000000`): kolor przyciemnienia.
- `opacity` (number 0–1, domyślnie `0.6`): krycie.

Jak reszta HUD, `messageBackdrop` może być nadpisany **per-mapa**
(`assets/world/maps/<map>/data/hud-layout.json`).

## Typy Elementów

### 1. Text (Tekst)

Pojedynczy element tekstowy.

```json
{
  "id": "health_text",
  "type": "text",
  "data_source": "player.health",
  "position": {
    "x": 25,
    "y": "top",
    "anchor": "top-left",
    "offset_y": -23
  },
  "text": "HP: {health.hp}",
  "font_size": 18,
  "color": "#FFFFFF",
  "shadow": false,
  "shadow_color": "#000000",
  "shadow_offset_x": 1,
  "shadow_offset_y": 1
}
```

### 2. Text Group (Grupa Tekstów)

Grupa powiązanych elementów tekstowych.

```json
{
  "id": "player_stats",
  "type": "text_group",
  "data_source": "player.stats",
  "position": {
    "x": 25,
    "y": "top",
    "anchor": "top-left",
    "offset_y": -50
  },
  "elements": [
    {
      "text": "KILLS: {stats.kills}   DEATHS: {stats.deaths}",
      "color": "#FFFFFF",
      "font_size": 18,
      "offset_y": 0
    },
    {
      "text": "ACCURACY: {stats.accuracy}%",
      "color": "#FFFFFF",
      "font_size": 18,
      "offset_y": -25
    }
  ]
}
```

### 3. Bar (Pasek Postępu)

Pasek postępu (np. pasek zdrowia).

```json
{
  "id": "health_bar",
  "type": "bar",
  "data_source": "player.health",
  "position": {
    "x": 20,
    "y": "top",
    "anchor": "top-left",
    "offset_y": -30
  },
  "size": {
    "width": 150,
    "height": 15
  },
  "colors": {
    "background": "#333333",
    "fill": "#00FF00",
    "warning": "#FFFF00",
    "critical": "#FF0000"
  },
  "direction": "horizontal"
}
```

**Kolor wypełnienia** dobierany jest **proporcjonalnie** do wartości (`{data_source}.percent`, zakres 0–1), przez płynną interpolację między trzema kolorami z `colors`:

- `fill` przy 100%,
- `warning` przy 50%,
- `critical` przy 0%.

Nie ma twardych progów — barwa przechodzi gładko (np. ~75% → zielono-żółty, ~25% →
pomarańczowo-czerwony). Interpolacja liniowa: `critical → warning` w dolnej połowie
i `warning → fill` w górnej. (Pole `critical_threshold` zostało usunięte — nie jest już potrzebne.)

### 4. Panel (Panel)

Kontener z tłem i elementami wewnętrznymi.

```json
{
  "id": "weapon_panel",
  "type": "panel",
  "data_source": "player.weapon",
  "position": {
    "x": "right",
    "y": "bottom",
    "anchor": "bottom-right",
    "offset_x": -220,
    "offset_y": 30
  },
  "size": {
    "width": 210,
    "height": 70
  },
  "background_color": "#333333AA",
  "elements": [
    // Elementy wewnętrzne
  ]
}
```

### 5. Icon (Ikona)

Element graficzny (np. ikona broni).

```json
{
  "id": "weapon_icon",
  "type": "icon",
  "data_source": "player.weapon",
  "position": {
    "x": 0,
    "y": 0,
    "anchor": "top-left",
    "offset_x": -145,
    "offset_y": 5
  },
  "size": 58,
  "default_icon": "icons/default.png",
  "tint": "#FFFFFF",
  "preserve_aspect_ratio": true
}
```

### 6. Slot List (Sloty Ekwipunku)

Rząd (lub kolumna) slotów ekwipunku związany z kolekcją. Renderuje jeden slot na wpis: ikona lub kolor, numer, licznik oraz podświetlenie aktywnego slotu.

```json
{
  "id": "weapon_hotbar",
  "type": "slot_list",
  "data_source": "player.weapons",
  "position": { "x": "center", "y": 16, "anchor": "top-center" },
  "direction": "horizontal",
  "slot_size": 48,
  "spacing": 6,
  "max_slots": 9,
  "active_highlight_color": "#FFCC00",
  "background_color": "#000000AA",
  "show_count": true,
  "show_index": true,
  "default_icon": "icons/default.png"
}
```

Pola:

- `data_source` — kolekcja: `player.weapons`, `player.items` (konsumpcyjne) lub `player.ammo`.
- `direction` — `horizontal` | `vertical`.
- `slot_size`, `spacing`, `max_slots` (`0` = bez limitu).
- `active_highlight_color` — ramka aktywnego slotu.
- `background_color` — tło slotu (obsługuje `#RRGGBBAA`).
- `show_count` — licznik (magazynek broni / liczba konsumpcyjnych / ilość amunicji).
- `show_index` — numer `1–9` (mapuje się na klawisze `WEAPON_1..9`).
- `default_icon` — ikona zastępcza dla wpisów bez własnej.

Ikony slotów: bronie z `WeaponComponent.iconPath`, konsumpcyjne z `UsableItem.icon` (fallback `UsableItem.color`), amunicja pokazuje skróconą etykietę `ammoId` + liczbę.

## System Pozycjonowania

### Kotwice (Anchors)

Kotwice określają punkt odniesienia dla pozycjonowania:

- `top-left` - lewy górny róg
- `top-center` - góra na środku
- `top-right` - prawy górny róg
- `center-left` - środkowy lewy
- `center` - środek ekranu
- `center-right` - środkowy prawy
- `bottom-left` - lewy dolny róg
- `bottom-center` - dół na środku
- `bottom-right` - prawy dolny róg

### Współrzędne

- **Wartości liczbowe**: piksele od krawędzi ekranu
- **Wartości tekstowe**: `"left"`, `"right"`, `"center"`, `"top"`, `"bottom"`
- **Offsety**: `offset_x`, `offset_y` dla precyzyjnego pozycjonowania

### Przykłady

```json
// Lewy górny róg, 20px od lewej, 30px od góry
{
  "x": 20,
  "y": "top",
  "anchor": "top-left",
  "offset_y": -30
}

// Prawy dolny róg, 220px od prawej, 30px od dołu
{
  "x": "right",
  "y": "bottom",
  "anchor": "bottom-right",
  "offset_x": -220,
  "offset_y": 30
}

// Środek ekranu
{
  "x": "center",
  "y": "center",
  "anchor": "center"
}
```

## System Danych (Data Sources)

### Dostępne Źródła Danych

- `player.health` - zdrowie gracza
- `player.stats` - statystyki gracza
- `player.score` - wynik i fala
- `player.weapon` - informacje o broni
- `system` - globalne wartości systemu (np. komunikaty)

### Template Strings

Szablon tekstowy używa placeholderów w formacie `{zrodlo.pole}`:

```json
{
  "text": "HP: {health.hp} / {health.maxHp}"
}
```

### Dostępne Pola

#### player.health

- `{health.hp}` - aktualne zdrowie
- `{health.maxHp}` - maksymalne zdrowie
- `{health.percent}` - procent zdrowia (0-100)

#### player.stats

- `{stats.kills}` - liczba zabójstw
- `{stats.deaths}` - liczba śmierci
- `{stats.accuracy}` - celność (0-100)

#### player.score

- `{score.score}` - wynik punktowy
- `{score.wave}` - numer fali

#### player.weapon

- `{weapon.name}` - nazwa broni
- `{weapon.ammoText}` - **cały** odczyt amunicji, np. `AMMO: 12 / 30`; **pusty** dla broni
  z `consumesAmmo: false` (ostrze). Używać tego zamiast składania linii z dwóch liczb: przy
  składaniu nie da się usunąć etykiety ani ukośnika, więc ostrze wyświetlałoby `AMMO: 0 / 0`
  i wyglądałoby na broń pustą, a nie na taką, która nigdy się nie kończy
- `{weapon.magazineAmmo}` - amunicja w magazynku
- `{weapon.reserveAmmo}` - amunicja w rezerwie
- `{weapon.maxMagazineAmmo}` - pojemność magazynka
- `{weapon.id}` - ID broni

#### system

- `{message}` - treść komunikatu systemowego

## Kolory

Kolory są określane w formacie HEX:

```json
{
  "color": "#FFFFFF",      // biały
  "color": "#FF0000",      // czerwony
  "color": "#00FF00",      // zielony
  "color": "#0000FF",      // niebieski
  "color": "#333333AA"     // szary z przezroczystością (AA = 170/255 ≈ 67%)
}
```

## Skalowanie

Wszystkie wartości pozycji i rozmiarów są automatycznie skalowane względem wysokości viewportu. System używa wzoru:

```java
scale = viewportHeight / 600f
```

Oznacza to, że:

- Wartość `600` w pliku konfiguracyjnym odpowiada pełnej wysokości ekranu
- Wszystkie wymiary są proporcjonalne do rozdzielczości

## Przykładowa Konfiguracja

Kompletny przykład konfiguracji HUD odpowiadający domyślnemu układowi:

```json
{
  "version": "1.0.0",
  "layout": {
    "elements": [
      {
        "id": "health_bar",
        "type": "bar",
        "data_source": "player.health",
        "position": {
          "x": 20,
          "y": "top",
          "anchor": "top-left",
          "offset_y": -30
        },
        "size": {
          "width": 150,
          "height": 15
        },
        "colors": {
          "background": "#333333",
          "fill": "#00FF00",
          "warning": "#FFFF00",
          "critical": "#FF0000"
        },
        "direction": "horizontal"
      },
      {
        "id": "health_text",
        "type": "text",
        "data_source": "player.health",
        "position": {
          "x": 25,
          "y": "top",
          "anchor": "top-left",
          "offset_y": -23
        },
        "text": "HP: {health.hp}",
        "font_size": 18,
        "color": "#FFFFFF"
      },
      {
        "id": "player_stats",
        "type": "text_group",
        "data_source": "player.stats",
        "position": {
          "x": 25,
          "y": "top",
          "anchor": "top-left",
          "offset_y": -50
        },
        "elements": [
          {
            "text": "KILLS: {stats.kills}   DEATHS: {stats.deaths}",
            "color": "#FFFFFF",
            "font_size": 18,
            "offset_y": 0
          },
          {
            "text": "ACCURACY: {stats.accuracy}%",
            "color": "#FFFFFF",
            "font_size": 18,
            "offset_y": -25
          }
        ]
      },
      {
        "id": "score_wave",
        "type": "text_group",
        "data_source": "player.score",
        "position": {
          "x": "right",
          "y": "top",
          "anchor": "top-right",
          "offset_x": -180
        },
        "elements": [
          {
            "text": "SCORE: {score.score}",
            "color": "#FFD700",
            "font_size": 18,
            "offset_y": -25
          },
          {
            "text": "WAVE: {score.wave}",
            "color": "#FF0000",
            "font_size": 18,
            "offset_y": -70
          }
        ]
      },
      {
        "id": "weapon_panel",
        "type": "panel",
        "data_source": "player.weapon",
        "position": {
          "x": "right",
          "y": "bottom",
          "anchor": "bottom-right",
          "offset_x": -220,
          "offset_y": 30
        },
        "size": {
          "width": 210,
          "height": 70
        },
        "background_color": "#333333AA",
        "elements": [
          {
            "id": "weapon_name",
            "type": "text",
            "data_source": "player.weapon",
            "position": {
              "x": 0,
              "y": 0,
              "anchor": "top-left",
              "offset_x": 0,
              "offset_y": 50
            },
            "text": "{weapon.name}",
            "font_size": 18,
            "color": "#00FFFF"
          },
          {
            "id": "ammo_text",
            "type": "text",
            "data_source": "player.weapon",
            "position": {
              "x": 0,
              "y": 0,
              "anchor": "top-left",
              "offset_x": 0,
              "offset_y": 25
            },
            "text": "{weapon.ammoText}",
            "font_size": 18,
            "color": "#FFFFFF"
          },
          {
            "id": "weapon_icon",
            "type": "icon",
            "data_source": "player.weapon",
            "position": {
              "x": 0,
              "y": 0,
              "anchor": "top-left",
              "offset_x": -145,
              "offset_y": 5
            },
            "size": 58,
            "default_icon": "icons/default.png",
            "tint": "#FFFFFF",
            "preserve_aspect_ratio": true
          }
        ]
      },
      {
        "id": "center_message",
        "type": "text",
        "data_source": "system",
        "position": {
          "x": "center",
          "y": "center",
          "anchor": "center",
          "offset_y": 75
        },
        "text": "{message}",
        "font_size": 18,
        "color": "#FFFF00"
      }
    ]
  }
}
```

## Wskazówki i Najlepsze Praktyki

1. **Używaj kotwic** - zapewnia to responsywność na różnych rozdzielczościach
2. **Testuj na różnych rozdzielczościach** - skalowanie może wymagać korekt
3. **Grupuj powiązane elementy** - używaj panelów dla elementów, które powinny być razem
4. **Używaj znaczących ID** - ułatwia to debugowanie i przyszłe modyfikacje
5. **Zachowaj czytelność** - formatuj JSON i używaj komentarzy (jeśli wspierane)
6. **Kopiuj i modyfikuj** - zacznij od domyślnej konfiguracji i dostosuj do potrzeb

## Rozwiązywanie Problemów

### Elementy nie wyświetlają się

1. Sprawdź czy plik JSON jest poprawny (walidacja składni)
2. Sprawdź czy ścieżka do pliku jest poprawna
3. Sprawdź logi dla komunikatów o błędach ładowania

### Elementy są w złych pozycjach

1. Sprawdź kotwice (anchor)
2. Sprawdź wartości offsetów
3. Upewnij się, że używasz odpowiednich wartości tekstowych (`"left"`, `"right"`, itp.)

### Template strings nie są zastępowane

1. Sprawdź czy nazwa źródła danych jest poprawna (`player.health`, itp.)
2. Sprawdź czy nazwa pola jest poprawna (`health.hp`, itp.)
3. Upewnij się, że komponent ECS istnieje dla gracza

## Integracja z Kodem

Aby załadować konfigurację HUD dla konkretnej mapy:

```java
UISystem uiSystem = ...;
uiSystem.loadHUDLayout("map_name");
```

Aby wyłączyć nowy system HUD i użyć starego (fallback):

```java
UISystem uiSystem = ...;
uiSystem.setUseNewHUDSystem(false);
```

## Aktualizacja Dokumentacji

W razie zmian w systemie, zaktualizuj ten dokument oraz plan implementacji w `docs/tasks/feature-configurable-hud.md`.
