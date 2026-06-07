# Przewodnik po Testowaniu Silnika (JGDX-Shooter-Engine)

Niniejszy dokument opisuje infrastrukturę testową, architekturę oraz dobre praktyki pisania testów dla silnika opartego na ECS.

## 🚀 Jak uruchamiać testy

Wszystkie testy są zarządzane przez Gradle. Możesz je uruchomić za pomocą polecenia:

```bash
./gradlew test
```

### Raporty z testów
Po zakończeniu testów, szczegółowy raport w formacie HTML jest dostępny w lokalizacji:
`build/reports/tests/test/index.html`

## 🛠 Tech Stack Testowy

*   **JUnit 5**: Główny framework testowy.
*   **Mockito**: Narzędzie do tworzenia atrap (mocków) obiektów, pozwalające na izolowanie testowanej logiki od zależności (np. `AssetService`, `GameMap`).
*   **AssertJ** (opcjonalnie): Do bardziej płynnych asercji.

## 🏗 Architektura Testów

Testy w projekcie są podzielone na dwie główne kategorie:

### 1. Testy Jednostkowe (Unit Tests)
Skupiają się na izolowanej logice pojedynczych systemów lub komponentów.
*   **Lokalizacja**: `src/test/java/pl/shooter/engine/ecs/systems/`
*   **Podejście**: Mockujemy `EntityManager` oraz inne serwisy. Weryfikujemy, czy system poprawnie modyfikuje komponenty encji lub publikuje zdarzenia na `EventBus`.
*   **Przykład**: `CollisionSystemTest` sprawdza algorytm `resolveOverlap` bez potrzeby ładowania mapy z pliku.

### 2. Testy Integracyjne (Integration Tests)
Weryfikują współpracę wielu systemów w ramach kompletnego cyklu gry.
*   **Przykład**: `CombatIntegrationTest` przechodzi przez cały proces: od spawnu przeciwnika, przez jego ruch, aż po śmierć w wyniku trafienia pociskiem.
*   **Zaleta**: Pozwalają wykryć błędy wynikające z błędnej komunikacji między systemami (np. brakujący `DeathEvent`).

## 💡 Dobre Praktyki

1.  **Headless Testing**: Testy nie powinny wymagać inicjalizacji okna LibGDX (`Lwjgl3Application`). Unikaj używania statycznych metod `Gdx.*` bezpośrednio w testowanej logice lub mockuj je, jeśli to konieczne.
2.  **Arrange-Act-Assert**:
    *   **Arrange**: Przygotuj encje i komponenty.
    *   **Act**: Wywołaj metodę `update(deltaTime)` na testowanym systemie.
    *   **Assert**: Sprawdź stan końcowy komponentów (np. `assertTrue(health.isDead)`).
3.  **Wstrzykiwanie Zależności**: Wszystkie serwisy i menedżery powinny być przekazywane do systemów przez konstruktor, co ułatwia ich mockowanie w testach.

## 📝 Dodawanie nowych testów

Przy dodawaniu nowej mechaniki (np. nowej umiejętności AI), stwórz odpowiadającą jej klasę testową:
1. Skopiuj szkielet z `DamageSystemTest`.
2. Zaimplementuj przypadki brzegowe (np. co się stanie, gdy HP spadnie poniżej zera).
3. Uruchom `./gradlew test` przed zrobieniem commitu.
