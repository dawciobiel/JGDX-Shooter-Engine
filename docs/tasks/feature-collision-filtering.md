# Plan prac: System Filtrowania Kolizji (Bitmaski)

Celem zadania jest rozwiązanie problemu kolizji między pociskami oraz zapewnienie profesjonalnego systemu zarządzania interakcjami fizycznymi w silniku.

## 1. Analiza i Projektowanie
- [ ] Zdefiniowanie standardowych kategorii kolizji (np. WALL, PLAYER, ENEMY, PLAYER_PROJ, ENEMY_PROJ).
- [ ] Wybór miejsca przechowywania stałych bitowych (np. klasa `CollisionLayers`).
- [ ] Zaprojektowanie mapowania tekstowego w JSON (np. "category": "PLAYER_PROJ") na wartości bitowe.

## 2. Implementacja Techniczna
- [ ] **Modyfikacja `ColliderComponent.java`**:
    - Dodanie pól `category` (int) i `mask` (int).
- [ ] **Modyfikacja `CollisionSystem.java`**:
    - Implementacja wczesnego filtrowania par obiektów przy użyciu operacji bitowych: `(c1.mask & c2.category) != 0`.
- [ ] **Rozszerzenie `PrefabService.java`**:
    - Dodanie logiki deseralizacji kategorii z formatu String na Int, aby umożliwić czytelną konfigurację w plikach `.json`.

## 3. Konfiguracja Zasobów (Prefaby)
- [ ] Aktualizacja bazowych szablonów (`projectile_default.json`, `player_default.json`, `enemy_default.json`).
- [ ] Ustawienie masek dla pocisków gracza tak, aby ignorowały inne pociski gracza.
- [ ] Ustawienie masek dla przeciwników tak, aby nie blokowali się nawzajem (jeśli pożądane).

## 4. Testy i Walidacja
- [ ] **Testy jednostkowe**:
    - Rozbudowa `CollisionSystemTest.java` o przypadki testowe dla masek kolizji.
- [ ] **Testy manualne**:
    - Uruchomienie mapy `spawning_test` i weryfikacja, czy pociski miotacza płomieni przelatują przez siebie.
- [ ] **Dokumentacja**:
    - Opisanie systemu w `docs/architektura-kolizji.md`.
