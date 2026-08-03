# Techniczna mapa projektowania silnika

Poniżej techniczna mapa projektowania silnika dla gry zręcznościowej (2D, top-down / twin-stick).

---

## 1. Architektura bazowa

### ➤ ECS (Entity Component System)

* **Entity** – unikalne ID.
* **Component** – czyste dane (np. `TransformComponent`, `HealthComponent`).
* **System** – logika operująca na zestawach komponentów (np. `MovementSystem`).

### ➤ Centralna Komunikacja (Event Bus)

Systemy komunikują się asynchronicznie za pomocą zdarzeń (np. `ShootEvent`, `HitEvent`,
`DeathEvent`, `TriggerEvent`). Pozwala to na całkowite odseparowanie logiki (np. walki) od efektów
(np. dźwięku czy cząsteczek).

---

## 2. Kluczowe Komponenty

### Ruch i Pozycja

* `TransformComponent`: {x, y, rotation}
* `VelocityComponent`: {vx, vy}
* `SteeringComponent`: Parametry dla algorytmów Steering Behaviors.

### Walka i Statystyki

* `HealthComponent`: {hp, maxHp, isDead, corpseDuration, hasBlood}
* `WeaponComponent`: {damage, fireRate, ammo, spread, projectilesPerShot, type}
* `ProjectileComponent`: {ownerId, damage, lifetime, behavior, explosionRadius}
* `InventoryComponent`: Zarządzanie listą broni i amunicją.

### Wizualizacja i Efekty

* `ObjectRendererComponent`: Proste kształty (koło, prostokąt, kolor, alpha) dla obiektów.
* `RendererComponent`: Proceduralne lub rastrowe renderowanie postaci (tryb PROCEDURAL / SPRITE).
* `TextureComponent`: Statyczne sprite'y z automatycznym rozwiązywaniem ścieżek.
* `AnimationComponent`: Animacje klatkowe (obsługa arkuszy SHEET lub pojedynczych plików).
* `LightComponent`: {radius, color, intensity} — Dynamiczne oświetlenie 2D.
* `ParticleComponent`: Czas życia i zachowanie cząsteczek.

### Logika i Interakcja

* `AIComponent`: Stan maszyny stanów przeciwnika i ścieżka (Pathfinding).
* `TriggerComponent`: Definiowanie stref akcji (dźwięki, wiadomości, teleporty) z parametrami `isLooping` i `volume`.
* `ColliderComponent`: Promień kolizji fizycznej.
* `NameComponent`: Wyświetlana nazwa jednostki.
* `SoundComponent`: Mapowanie akcji (HIT, DIE, SHOOT) na konkretne pliki dźwiękowe.

---

## 3. Systemy (Logika gry)

* `InputSystem`: Przetwarza wejście gracza na zdarzenia ruchu i walki.
* `BehaviorTreeSystem` & `PathfindingSystem`: Zaawansowane AI oparte na drzewach behawioralnych, grafie węzłów i algorytmie A*.
* `CollisionSystem`: Wykrywanie i reagowanie na kolizje (fizyka kołowa).
* `DamageSystem`: Obsługa obrażeń, punktacji, generowania przedmiotów (drop) i systemu zwłok.
* `RenderSystem`: Wielopasmowy proces renderowania (Scene Pass -> Light Pass -> Final Mix z shaderem).
* `LightSystem`: Dynamiczne generowanie mapy świateł (LightMap).
* `AmbientSoundSystem`: Zarządzanie muzyką i pętlami tła w zależności od terenu i triggerów.
* `WaveSystem`: Dynamiczne spawnowanie fal przeciwników wokół gracza.
* `TriggerSystem`: Obsługa interakcji gracza ze strefami akcji na mapie.

---

## 4. System Stanów (GameState Management)

Silnik zarządza stosem stanów (`GameStateManager`):

* `MenuState`: Główne menu gry z dynamicznym odkrywaniem map.
* `PlayState`: Główna pętla rozgrywki (izolacja zasobów mapy).
* `PauseState`: Nakładka pauzy z możliwością powrotu do menu (czyści cały stos stanów).

---

## 5. Konfiguracja i Dane (Data-Driven)

### ➤ Konfiguracja silnika (`assets/data/configs/`)

Silnik używa konfiguracji plikowej (TOML + JSON) ładowanej przez `ConfigService`, bez konieczności rekompilacji:

* `engine.toml`: Ścieżki (`[data.paths]`), role encji, debug, wydajność, combat.
* `rendering.toml`: Rozdzielczość, oświetlenie globalne (ambient), HUD, kursor.
* `physics.toml`, `input.toml` / `input.json`, `game.json`, `session.toml`, `hud-layout.json`.

Szczegóły: `architektura-zasobow-i-konfiguracji.md`.

### ➤ Architektura Map (Tiled + izolacja zasobów)

Każda mapa jest samodzielnym pakietem w `assets/world/maps/<map_name>/`:

* `data/map.tmx`: Mapa Tiled — warstwy kafelków + warstwa obiektów `entities`.
* `data/config.json`: Metadane silnikowe (`MapMetadata`): render, audio, gameplay, completion.
* opcjonalnie `audio/`, `backgrounds/`, `nav/`, `scripts/`, `tilesets/`.

Szczegóły: `architektura-map.md`.

---

## 6. Oświetlenie i Shadery

Silnik implementuje oświetlenie oparte na shaderach i Frame Buffer Objects (FBO):

1. **Pass 1**: Renderowanie całej sceny do `sceneFbo`.
2. **Pass 2**: Renderowanie świateł (z `LightComponent`) do `lightMapFbo`.
3. **Pass 3**: Miksowanie obu buforów w shaderze `lighting.frag` (Multiply Blending).
Ścieżki do shaderów są konfigurowalne w plikach konfiguracyjnych z `assets/data/configs/`.

---

## 7. Zarządzanie Zasobami (Asset Handling)

* **AssetService**: Resolver ścieżek stosujący kaskadę: map-local (`world/maps/<id>/local/`) →
  współdzielone encje (`assets/entities/`) → wspólne (`world/<type>/common/`) → globalne (`ui/`,
  `audio/`).
* **AudioService**: Zarządza dźwiękami i muzyką. Każda mapa posiada własną instancję serwisu, która
  jest całkowicie zwalniana (`dispose()`) przy zmianie poziomu, co zapobiega wyciekom dźwięku
  ("ghost audio").
* **JsonService**: Udostępnia ujednolicony singleton `ObjectMapper` dla całego silnika.

---

## 8. Status i Roadmap

> Źródłem prawdy o statusie zadań są `docs/tasks.md` (otwarte) oraz
> `docs/tasks-completed.md` (zrealizowane). Poniżej skrót zgodny z kodem.

## Zrealizowane

* **Zarządzanie pamięcią**: generacyjny ZGC; zasoby mapy zwalniane przy zmianie poziomu (świeże instancje `AssetService` / `AudioService` per mapa) — brak wycieków.
* **Profiler wydajności**: `Engine.getPerformanceData()` + flaga `debug.showProfiler`.
* **Ekran ładowania**: `LoadingState` z paskiem postępu (`ProgressBar` ← `AssetService.getProgress()`).
* **System zapisu**: `SaveService` (`SaveSnapshot` / `EntitySnapshot`), quicksave / quickload w `PlayState`.
* **Testy kolizji i fizyki**: pokrycie A*, walkability, kolizji i Z-orderingu (Etap 15); pchanie obiektów przez `PushingSystem`.
* **Konfigurowalny HUD**: układ z `hud-layout.json` (`UISystem`) — patrz `hud-layout-guide.md`.
* **Bronie wybuchowe**: C4 (zdalny zapłon), wyrzutnia granatów (odbicia + zapłon czasowy), mina — obsługa w `DetonationSystem`.

## W toku / planowane

* **Gossip System**: weryfikacja działania na mapach `gossip_test_los` i `gossip_test_telepath`.
* **Zaawansowane AI**: flanking, retreat / regroup, cover system.
* **Progresja gracza**: statystyki postaci (XP / poziomy), scoring, podsumowanie po zakończeniu mapy.
* **Ekwipunek i przedmioty**: inventory UI, pickup / drop / use.
* **Tła animowane**: parallax / krawędziowe (deszcz, woda, las, poruszająca się trawa).
* **Pogoda i cykl dnia/nocy**: dynamiczne oświetlenie oraz efekty pogodowe wpływające na widoczność i rozgrywkę.
* **Refactoring**: duplikat klasy `JsonService` (`engine.config` vs `engine.util`), scalenie pakietów `utils`.
