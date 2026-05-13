# Plan Refaktoryzacji Architektury Deserializacji (night-config)

Ten dokument opisuje plan naprawy i ulepszenia systemu wczytywania konfiguracji po przejściu na bibliotekę `night-config`.

## 1. Diagnoza Bieżących Problemów

### A. ClassCastException (PlayerConfig vs Entity)
* **Przyczyna**: Kolizja nazw typów. Zarówno `session.toml` (konfiguracja sesji) jak i `PLAYER_template_procedural/config.json` (prefab ECS) używają `type = "PLAYER"`. 
* **Skutek**: `EntityBuilderRegistry` używa `PlayerBuilder` (który zwraca `PlayerConfig`) nawet gdy silnik oczekuje encji ECS.
* **Rozwiązanie**: Zmiana typu w prefabach ECS na `CHARACTER` lub inny unikalny identyfikator, aby odróżnić je od meta-konfiguracji sesji.

### B. Ostrzeżenie "Unknown component alias: 'empty'"
* **Przyczyna**: Prawdopodobnie artefakt procesu konwersji `night-config` -> `Jackson`. Niektóre puste sekcje lub specyficzne formatowanie mogą być interpretowane jako klucze o wartości "empty".
* **Rozwiązanie**: Weryfikacja metody `ConfigService.convertToPojo` oraz mapowania w `PrefabEntityBuilder`.

### C. Problem Architektoniczny session.toml
* **Diagnoza**: Plik `session.toml` pełni obecnie rolę hybrydy między profilem gracza a stanem sesji, co powoduje redundancję. Pole `startingEquipment` oraz `characterPrefab` w `session.toml` kolidują z założeniem, że to mapa powinna definiować te parametry.
* **Rozwiązanie**: 
    1. Rozdzielenie **Profilu Gracza** (dane statyczne: `nickname`) od **Definicji Misji/Mapy** (dane o postaci: `characterPrefab`, `startingEquipment`).
    2. Usunięcie `characterPrefab` z `session.toml`. Od teraz to mapa (w pliku `config.json` lub bezpośrednio w warstwie obiektów `map.tmj`) decyduje, jakim prefabem steruje gracz.
    3. `session.toml` (w `assets/`) zostaje uproszczony do minimum (tylko `nickname` i opcje globalne).

## 2. Projekt Nowej Architektury

### A. Natywne Mapowanie night-config
* Zamiast polegać na `Jackson.convertValue(map)`, stworzymy dedykowany `ConfigMapper`, który będzie mapował obiekty `com.electronwill.nightconfig.core.Config` bezpośrednio na POJO lub komponenty ECS.
* Wykorzystanie `ConfigSpec` do walidacji struktury plików podczas ładowania (Fast-Fail).

### B. Unifikacja Modeli Danych
* Scalenie `EntityPrefab` i `EntityConfig` w jeden spójny model.
* Wprowadzenie jasnego rozróżnienia między `SessionConfig` (meta-dane) a `EntityPrefab` (dane gry).

### C. Poprawa EntityBuilderRegistry
* Builder powinien być wybierany nie tylko na podstawie pola `type`, ale również kontekstu (np. folderu lub oczekiwanej klasy wyjściowej).

## 3. Kroki Implementacyjne

### Krok 1: Naprawa Krytyczna (Fix & Run)
1. Zmiana `type: "PLAYER"` na `type: "CHARACTER"` w pliku `assets/entities/prefabs/PLAYER_template_procedural/config.json`.
2. Upewnienie się, że `ConfigService` poprawnie rejestruje builder dla `CHARACTER`.

### Krok 2: Refaktoryzacja ConfigService
1. Implementacja `ConfigMapper` wspierającego natywne typy `night-config`.
2. Dodanie walidacji schematów (Specs) dla najważniejszych plików (`engine.toml`, `physics.toml`, `rendering.toml`).

### Krok 3: Czyszczenie PrefabService
1. Ujednolicenie logiki ładowania prefabów.
2. Rozwiązanie problemu dziedziczenia (`parent`) przy użyciu natywnych funkcji `night-config` (jeśli dostępne) lub poprawionej logiki merge'owania.

### Krok 4: Weryfikacja i Testy
1. Uruchomienie gry i sprawdzenie logów pod kątem ostrzeżeń o nieznanych komponentach.
2. Testy spawnowania gracza i przeciwników z nowym systemem.
