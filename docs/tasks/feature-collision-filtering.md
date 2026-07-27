# Plan prac: System Filtrowania Kolizji (Bitmaski) — ZREALIZOWANE ✅

Celem zadania jest rozwiązanie problemu kolizji między pociskami oraz zapewnienie profesjonalnego systemu zarządzania interakcjami fizycznymi w silniku.

> **Status:** Funkcja wdrożona i działa. Na miejscu są: `CollisionLayers`, pola `category`/`mask` w
> `ColliderComponent`, filtr bitmaskowy w `CollisionSystem`, deserializacja String→int oraz maski w
> szablonach bazowych. Jedyny otwarty punkt to brak dedykowanych testów jednostkowych masek (patrz
> sekcja 4).

## 1. Analiza i Projektowanie

- [x] Zdefiniowanie standardowych kategorii kolizji (WALL, PLAYER, ENEMY, PLAYER_PROJ, ENEMY_PROJ, PICKUP, TRIGGER, OBJECT).
- [x] Wybór miejsca przechowywania stałych bitowych — klasa `CollisionLayers`.
- [x] Zaprojektowanie mapowania tekstowego w JSON (np. `"category": "PLAYER_PROJ"`) na wartości bitowe.

## 2. Implementacja Techniczna

- [x] **Modyfikacja `ColliderComponent.java`**:
  - Dodane pola `category` (int) i `mask` (int).
- [x] **Modyfikacja `CollisionSystem.java`**:
  - Wczesne filtrowanie par obiektów operacjami bitowymi: `(c1.mask & c2.category) != 0 && (c2.mask & c1.category) != 0`.
- [x] **Deserializacja kategorii String→Int** — zrealizowana w `ColliderComponent` przez
      `@JsonSetter` dla `category`/`mask` (obsługuje String, liczbę oraz listę nazw), co umożliwia
      czytelną konfigurację w plikach `.json`.

## 3. Konfiguracja Zasobów (Prefaby)

- [x] Aktualizacja bazowych szablonów (`projectile_default.json`, `player_default.json`, `enemy_default.json`).
- [x] Ustawienie masek dla pocisków gracza tak, aby ignorowały inne pociski gracza.
- [x] Ustawienie masek dla przeciwników tak, aby nie blokowali się nawzajem.

## 4. Testy i Walidacja

- [ ] **Testy jednostkowe** — *pozostało do zrobienia*: `CollisionSystemTest.java` nie zawiera jeszcze przypadków dla masek kolizji (filtrowanie bitmaskowe nie jest pokryte testem).
- [x] **Testy manualne**: mapa `spawning_test` — pociski miotacza płomieni przelatują przez siebie.
- [x] **Dokumentacja**: system opisany w `docs/architektura-kolizji.md` (kategorie, mechanizm maskowania, konfiguracja JSON, scenariusze — w tym pickupy z `mask: NONE`).
