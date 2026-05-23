# Strojenie Nawigacji i Omijania Przeszkód AI

Ten dokument opisuje parametry, które można korygować w celu poprawy płynności ruchu jednostek AI, szczególnie w kontekście omijania rogów ścian i przeszkód.

## 1. Marginesy w NavigationGraph.java

Klasa: `pl.shooter.engine.ai.pathfinding.NavigationGraph`

### Margines chodliwości (isTileFullyWalkable)
*   **Zmienna:** `margin` w metodzie `update` (obecnie `15f`).
*   **Opis:** Określa, jak blisko ściany może zostać wygenerowany węzeł ścieżki.
*   **Wpływ:** 
    *   Większa wartość (np. `15f`) wymusza generowanie ścieżki dokładnie w centrum korytarzy.
    *   Mniejsza wartość (np. `4f`) pozwala AI podchodzić bliżej ścian, co zwiększa ryzyko zahaczenia o narożnik.

### Margines widoczności (canSee)
*   **Zmienna:** `margin` w metodzie `canSee` (obecnie `22f`).
*   **Opis:** Margines bezpieczeństwa używany podczas wygładzania ścieżki (usuwania zbędnych punktów pośrednich).
*   **Wpływ:**
    *   Większa wartość (np. `22f`) sprawia, że AI omija narożniki szerokim łukiem.
    *   Mniejsza wartość (np. `5f`) powoduje, że AI "ścina" zakręty, co może prowadzić do blokowania się na geometrii kafelka.

## 2. Promień nawigacji w PathfindingSystem.java

Klasa: `pl.shooter.engine.ecs.systems.PathfindingSystem`

*   **Zmienna:** `MAX_NAV_RADIUS` (obecnie `40f`).
*   **Opis:** Maksymalny promień kolizji uwzględniany przy wyliczaniu dostępności ścieżki dla dużych jednostek.
*   **Wpływ:** Powinien być co najmniej tak duży jak największy `ColliderComponent.radius` w grze, plus niewielki zapas.

## 3. Parametry Steering w AISystem.java

Klasa: `pl.shooter.engine.ecs.systems.AISystem`

### FollowPath - pathOffset i predictionTime
*   **Linia:** `new FollowPath<>(steering, path, 25f, 0.2f)`
*   **Opis:** 
    *   `pathOffset` (`25f`): Jak daleko "przed siebie" na ścieżce patrzy AI. Większa wartość to płynniejsze łuki, mniejsza to sztywniejsze trzymanie się linii.
    *   `predictionTime` (`0.2f`): Czas przewidywania pozycji. Pomaga w płynnym wchodzeniu w zakręty.

## Wskazówki przy tuningowaniu
1. Jeśli jednostki **"haczą" o rogi**, zwiększ `margin` w `canSee`.
2. Jeśli jednostki **nie mogą przejść przez wąskie korytarze**, zmniejsz `margin` w `update`.
3. Jeśli ruch jest **szarpany na zakrętach**, zwiększ `pathOffset` w `AISystem`.
