# Plan wdrożenia: Uzupełnienie zasobów dla pojedynczego obiektu typu ENEMY (Asset Completion)

Ten plan opisuje ustandaryzowaną, powtarzalną procedurę uzupełniania zasobów graficznych i dźwiękowych dla pojedynczego przeciwnika (na przykładzie istniejącego szablonu `ENEMY_zombie_runner`). Obejmuje on wymagane zasoby, strukturę katalogów, proces generowania atlasów LibGDX, podłączenie zasobów do konfiguracji jednostki oraz niezbędne usprawnienia silnika, które zapewnią poprawne odtwarzanie animacji ataku i dźwięków w grze.

---

## Podsumowanie analizy technicznej
Podczas analizy kodu silnika zidentyfikowałem kluczowe zależności:
1. **Texture Atlas**: Silnik używa standardowego mechanizmu LibGDX `findRegions(regionNamePrefix)`, co oznacza, że automatycznie rozpoznaje ponumerowane klatki w atlasie (np. `skeleton-idle` dla plików `skeleton-idle_0.png`, `skeleton-idle_1.png` itd.).
2. **Animation States**: Obsługiwane są stany animacji: `IDLE`, `WALK`, `SHOOT`, `ATTACK`, `HIT`, `DIE`.
3. **Sound Action Paths**: Komponent `SoundComponent` (klasa `Sound`) pozwala zmapować akcje `HIT` i `DEATH` bezpośrednio do plików dźwiękowych, które odtwarza `SoundSystem`.
4. **Brakujące ogniwo w animacji ataku**: W klasie `AnimationSystem` brakuje logiki wprowadzającej jednostkę w stan `SHOOT` lub `ATTACK` w momencie oddania strzału lub ataku wręcz. Stan ten jest tylko podtrzymywany, ale nigdy nie jest aktywowany. W planie proponuję poprawkę tego stanu.

---

## 1. Wymagane zasoby (Zasoby dla pojedynczego ENEMY)

Dla każdego pełnego obiektu typu `ENEMY` potrzebujemy następującego zestawu zasobów:

### A. Tekstury i klatki animacji (Sprites)
Wszystkie pliki w formacie PNG z przezroczystością, ułożone jako pojedyncze klatki w katalogu `raw/` o spójnym nazewnictwie z sufiksem indeksu (np. `nazwa_indeks.png`):
*   **Animacja spoczynku (IDLE)**: `idle_0.png` do `idle_16.png` (płynna animacja oddechu/oczekiwania).
*   **Animacja ruchu (WALK)**: `walk_0.png` do `walk_16.png` (cykl biegu).
*   **Animacja ataku (ATTACK)**: `attack_0.png` do `attack_8.png` (zamach wręcz).
*   **Animacja śmierci (DIE)**: Ponieważ nie ma dedykowanych klatek śmierci dla Zombie, stan ten tymczasowo zamapujemy na pierwszą klatkę animacji spoczynku (`idle`).

### B. Efekty dźwiękowe (Audio SFX)
Pliki audio w formacie WAV (mono, próbkowanie dopasowane do LibGDX, 44.1kHz):
*   **Dźwięk otrzymania obrażeń (HIT)**: `hit.wav` (krótki jęk, odgłos uderzenia).
*   **Dźwięk śmierci (DEATH)**: `death.wav` (ostatni ryk/upadek).

### C. Konwencja nazewnicza plików zasobów (Naming Convention)
Aby zapewnić pełną przenośność zasobów między systemami operacyjnymi oraz ułatwić zarządzanie i automatyczne pakowanie, obowiązuje następująca ścisła konwencja:
*   **Tylko małe litery i brak spacji**: Wszystkie nazwy plików (graficznych i dźwiękowych) piszemy wyłącznie małymi literami, bez spacji. Słowa w wielowyrazowych nazwach oddzielamy podkreśleniem `_` (np. `zombie_runner.wav`).
*   **Generowanie regionów klatek**: Ponieważ pliki graficzne znajdują się w odizolowanym katalogu przeciwnika (np. `ENEMY_zombie_runner/sprites/raw/`), nie dodajemy nazwy przeciwnika do nazwy każdego pliku. Nazywamy je bezpośrednio według schematu:
    `[nazwa_akcji]_[indeks_klatki].png`
    Przykład: `idle_0.png`, `idle_1.png` ... `walk_0.png` ... `attack_0.png` ... `die_0.png`.
*   **Znak podkreślenia przed indeksem**: Znak podkreślenia `_` przed cyfrą (np. `idle_0.png`) jest automatycznie wykrywany przez LibGDX `TexturePacker` jako separator indeksu klatki, co po spakowaniu daje w pliku `.atlas` poprawną strukturę `index: 0`, `index: 1` itp., bez rozbijania na oddzielne, unikalne regiony.


---

## 2. Struktura katalogów dla pojedynczego obiektu

Aby zapewnić pełną izolację zasobów (zgodnie z zasadą **Asset Isolation** w dokumentacji architektury), każdy prefabrykat przeciwnika musi posiadać autonomiczną strukturę folderów wewnątrz `assets/entities/prefabs/`:

```text
assets/entities/prefabs/ENEMY_zombie_runner/
│
├── config.json              # Główny plik konfiguracyjny (komponenty, statystyki, definicje zasobów)
│
├── sprites/                 # Katalog na tekstury
│   ├── raw/                 # [DEWELOPERSKI] Pojedyncze klatki PNG przed spakowaniem
│   │   ├── idle_0.png
│   │   ├── walk_0.png
│   │   └── ...
│   ├── zombie.atlas         # [WYGENEROWANY] Plik opisu atlasu LibGDX
│   └── zombie.png           # [WYGENEROWANY] Spakowany arkusz tekstur (spritesheet)
│
└── audio/                   # Katalog na lokalne efekty dźwiękowe
    ├── hit.wav
    └── death.wav
```

> [!NOTE]
> Podkatalog `sprites/raw/` służy deweloperowi do przechowywania czystych klatek źródłowych. Wersja produkcyjna gry wczytuje wyłącznie pliki `.atlas` oraz powiązane pliki graficzne bezpośrednio z katalogu `sprites/`.

---

## 3. Narzędzia i proces pakowania tekstur (Texture Packing)

Do tworzenia plików `.atlas` i spakowanych spritesheetów wykorzystujemy standardowy i zautomatyzowany **LibGDX TexturePacker**.

### Wybór narzędzia:
*   **Automatyzacja CLI (Zalecane)**: Użycie dostarczonego w projekcie pliku JAR `tools/converters/gdx-textures/runnable-texturepacker.jar` bez konieczności uruchamiania interfejsu graficznego.
*   **Narzędzie GUI (Opcjonalne)**: Uruchomienie `tools/converters/gdx-textures/gdx-texture-packer/gdx-texture-packer.jar` w trybie graficznym do wizualnego dopasowywania marginesów (paddingu), usuwania pustych przestrzeni itp.

### Powtarzalna komenda CLI do generowania atlasu:
Uruchamiana z głównego katalogu projektu:
```bash
java -cp tools/converters/gdx-textures/runnable-texturepacker.jar com.badlogic.gdx.tools.texturepacker.TexturePacker <katalog_wejściowy_png> <katalog_wyjściowy_atlasu> <nazwa_pliku_atlasu>
```

**Dla `ENEMY_zombie_runner`:**
```bash
java -cp tools/converters/gdx-textures/runnable-texturepacker.jar com.badlogic.gdx.tools.texturepacker.TexturePacker assets/entities/prefabs/ENEMY_zombie_runner/sprites/raw assets/entities/prefabs/ENEMY_zombie_runner/sprites zombie
```
Komenda ta automatycznie przeanalizuje klatki w folderze `raw/`, spakuje je do optymalnego pliku graficznego `zombie.png` i wygeneruje plik tekstowy `zombie.atlas`.

---

## 4. Podłączenie wytworzonych zasobów do konfiguracji jednostki (`config.json`)

Po wygenerowaniu atlasu i dodaniu dźwięków, konfigurujemy plik `config.json` danego przeciwnika w następujący sposób:

### Krok 1: Przełączenie renderera na tryb graficzny (`Renderer`)
Zmieniamy tryb renderingu z proceduralnego (`PROCEDURAL`) na sprite'owy (`SPRITE`) i definiujemy domyślny sprite:
```json
    "Renderer": {
      "mode": "SPRITE",
      "properties": {
        "radius": 12,
        "isCircle": true,
        "useWeaponGraphic": false,
        "atlasPath": "entities/prefabs/ENEMY_zombie_runner/sprites/zombie.atlas",
        "regionName": "idle",
        "width": 32,
        "height": 32
      }
    }
```

### Krok 2: Definicja stanów animacji (`Animation`)
Dodajemy komponent `Animation` mapujący stany gry na odpowiednie regiony w naszym atlasie:
```json
    "Animation": {
      "config": {
        "IDLE": {
          "type": "ATLAS",
          "path": "entities/prefabs/ENEMY_zombie_runner/sprites/zombie.atlas",
          "region": "idle",
          "frameDuration": 0.05
        },
        "WALK": {
          "type": "ATLAS",
          "path": "entities/prefabs/ENEMY_zombie_runner/sprites/zombie.atlas",
          "region": "walk",
          "frameDuration": 0.05
        },
        "ATTACK": {
          "type": "ATLAS",
          "path": "entities/prefabs/ENEMY_zombie_runner/sprites/zombie.atlas",
          "region": "attack",
          "frameDuration": 0.05
        },
        "DIE": {
          "type": "ATLAS",
          "path": "entities/prefabs/ENEMY_zombie_runner/sprites/zombie.atlas",
          "region": "idle",
          "frameDuration": 0.05
        }
      },
      "width": 32,
      "height": 32
    }
```

### Krok 3: Dodanie komponentu dźwiękowego (`Sound`)
Mapujemy akcje obrażeń (`HIT`) oraz śmierci (`DEATH`) bezpośrednio na ścieżki dźwiękowe:
```json
    "Sound": {
      "soundPaths": {
        "HIT": "assets/entities/prefabs/ENEMY_zombie_runner/audio/hit.wav",
        "DEATH": "assets/entities/prefabs/ENEMY_zombie_runner/audio/death.wav"
      }
    }
```

> [!IMPORTANT]
> Ścieżki dźwiękowe w komponencie `Sound` muszą zaczynać się od `assets/`, ponieważ `SoundSystem` i `AudioService` ładują je bezpośrednio poprzez `Gdx.files.internal(path)` bez użycia funkcji automatycznego rozwiązywania ścieżek `AssetService.resolvePath()`.

---

## 5. Czy coś jeszcze? Istotne usprawnienia silnika (Niezbędne poprawki)

Podczas analizy kodu zidentyfikowałem dwa obszary wymagające korekty w silniku gry, aby ten powtarzalny plan zasobów działał w 100% poprawnie:

### A. Poprawka `AnimationSystem` dla stanów SHOOT / ATTACK
Obecnie jednostki nigdy nie wchodzą w stan animacji `SHOOT` ani `ATTACK`. `AnimationSystem` jedynie potrafi go podtrzymać, jeśli zostałby wcześniej ustawiony. 
**Rozwiązanie**: Musimy rozbudować `AnimationSystem`, aby nasłuchiwał na zdarzenie strzału (`ShootEvent`) lub ataku wręcz i zmieniał stan animacji jednostki na odpowiednio `SHOOT` lub `ATTACK`, resetując przy tym czas klatki (`stateTime = 0`), aby animacja odegrała się od początku.

### B. Spójność rozwiązywania ścieżek audio
`SoundSystem` weryfikuje istnienie plików za pomocą surowego wywołania `Gdx.files.internal(resolved).exists()`. Warto zmodyfikować system dźwięków w przyszłości, aby korzystał z `assetService.resolvePath()`, co pozwoli na map-local overrides dla efektów dźwiękowych (np. inny dźwięk obrażeń na konkretnej mapie ze specyficznym echem). Tymczasowo w planie stosujemy pełną ścieżkę z prefiksem `assets/`.

---

## Proponowane zmiany w kodzie silnika (Opcjonalne, w ramach tego etapu)

### Silnik - Systemy i Konfiguracja

#### [MODIFY] [AnimationSystem.java](file:///home/dawciobiel/IdeaProjects/JGDX-Shooter-Engine/src/main/java/pl/shooter/engine/ecs/systems/AnimationSystem.java)
*   Subskrypcja zdarzenia `ShootEvent` (lub zdarzeń ataku wręcz) w celu natychmiastowej zmiany stanu animacji `AnimationComponent.currentState` na `State.SHOOT` lub `State.ATTACK` i wyzerowania `stateTime`.

#### [MODIFY] [ENEMY_zombie_runner config.json](file:///home/dawciobiel/IdeaProjects/JGDX-Shooter-Engine/assets/entities/prefabs/ENEMY_zombie_runner/config.json)
*   Przełączenie na renderowanie sprite'owe.
*   Dodanie komponentu animacji z regionami z atlasu.
*   Dodanie komponentu dźwiękowego ze ścieżkami lokalnymi.

---

## Plan weryfikacji (Verification Plan)

### Zautomatyzowane testy
1. **Uruchomienie skryptu walidacji zasobów**:
   ```bash
   python3 tools/validate_assets.py
   ```
   Upewnienie się, czy wszystkie pliki JSON mają poprawną strukturę i nie wywołują błędów parsera.
2. **Kompilacja i uruchomienie gry**:
   Uruchomienie gry za pomocą Gradle:
   ```bash
   ./gradlew run
   ```
   Zweryfikowanie logów konsoli (w tym `game_output.log`) pod kątem błędów wczytywania zasobów `[AssetManager] CRITICAL: File not found` lub `[AudioService] Sound file missing`.

### Weryfikacja manualna w grze
1. **Wygląd wizualny**: Upewnienie się, że `Fast Zombie` (zombie_runner) renderuje się jako animowany sprite (zamiast zielonego koła proceduralnego).
2. **Animacja spoczynku i ruchu**: Sprawdzenie czy animacja chodu płynnie przechodzi w animację bezczynności podczas zatrzymywania się jednostki.
3. **Animacja ataku**: Zweryfikowanie czy po zbliżeniu się do gracza i podjęciu próby ataku odtwarza się animacja ataku (dzięki proponowanej poprawce do `AnimationSystem`).
4. **Weryfikacja audio**: Uderzenie zombie i zabicie go powinno wywołać odpowiednio dźwięki `zombie_hit.wav` oraz `death.wav` określone w konfiguracji.
