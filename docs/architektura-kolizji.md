# Architektura Kolizji i Obrażeń

Dokument opisuje architekturę systemów fizycznych, detekcję kolizji oraz synchroniczny proces procesowania obrażeń w silniku gry.

## 1. Role Systemów w procesie kolizji

Logika jest rozproszona na wyspecjalizowane systemy w celu zapewnienia czytelności i uniknięcia błędów typu "drganie" (jittering):

| System | Odpowiedzialność | Interakcja z Pociskami |
| :--- | :--- | :--- |
| **LocalAvoidanceSystem** | Ślizganie się postaci po ścianach, korekta wektora prędkości. | **Ignoruje** (aby pociski nie ślizgały się po ścianach). |
| **CollisionSystem** | Sędzia fizyczny. Wykrywa `overlap` między koliderami. | **Tworzy `DamageRequest`** i zeruje prędkość pocisku. |
| **DamageSystem** | Egzekutor. Przetwarza `DamageRequest`, odejmuje HP. | **Zarządza wybuchem/usunięciem** pocisku. |

---

## 2. Diagram Przepływu Obrażeń (Pocisk -> Cel)

Silnik wykorzystuje komponenty typu **Request (Żądanie)** zamiast asynchronicznych zdarzeń, aby zapewnić natychmiastową reakcję w tej samej klatce obrazu.

```mermaid
graph TD
    A[CollisionSystem] -- Wykrycie kolizji --> B{Czy cel niszczalny?}
    B -- Tak --> C[Dodaj DamageRequest do OFIARY]
    B -- Tak --> D[Ustaw hasImpacted=true w POCISKU]
    C --> E[DamageSystem]
    D --> E
    E -- Przetworzenie klatki --> F[Odejmij HP ofierze]
    F -- HP <= 0 --> G[onEntityDeath: Usuń encję + VFX]
    G --> H[Usuń DamageRequest: Koniec procesu]
```

### Dlaczego to rozwiązanie?
- **Brak opóźnień**: Obrażenia są zadawane w tej samej klatce, w której nastąpił kontakt.
- **Brak "wiszących min"**: Skonsumowanie `DamageRequest` w tej samej klatce zapobiega wielokrotnemu zadawaniu obrażeń przez ten sam kontakt.

---

## 3. Specyficzne Scenariusze Kolizji

### A. Pocisk vs Pocisk (Zestrzeliwanie rakiet)
Kolizja w silniku jest **symetryczna**. System sprawdza obie strony jako potencjalnych atakujących.
1. `Pocisk 9MM` uderza w `Rakietę`.
2. `CollisionSystem` widzi, że `Rakieta` ma `HealthComponent`.
3. Dodaje `DamageRequest` do `Rakiety`.
4. System automatycznie dodaje również `DamageRequest` dla `Pocisku 9MM` (z wartością `FATAL_DAMAGE`), aby go zniszczyć po trafieniu.
5. `Rakieta` wybucha w `DamageSystem`.

### B. Pocisk vs Ściana (Wall Impact)
Ściany i obiekty statyczne oddziałują na pociski symetrycznie:
1. Gdy pocisk uderza w ścianę (mapy lub encji), ściana "zadaje" mu `FATAL_DAMAGE`.
2. Pocisk natychmiast wywołuje `onEntityDeath` i znika ze świata.
3. Jeśli ściana jest encją z `HealthComponent`, pocisk zadaje jej obrażenia, ale flaga `isIndestructible` zapobiega utracie HP, wyzwalając jedynie efekty wizualne (iskry).

### C. Postać vs Ściana (Smooth Sliding)
Zamiast fizycznego odpychania, używamy **Local Avoidance**:
1. Przed wykonaniem ruchu sprawdzamy `map.isWalkable()`.
2. Jeśli przeszkoda jest tylko z jednej strony (np. oś X), zerujemy `velocity.x`, ale pozwalamy na ruch w `velocity.y`.
3. Efekt: Postać płynnie "ślizga się" wzdłuż ściany, nawet jeśli gracz prze naprzód.

### D. Postać vs Postać (Ghost Movement)
Jednostki dynamiczne (Gracz, AI) **nie kolidują fizycznie** ze sobą (przenikają przez siebie). 
- **Zaleta**: Brak blokowania się w przejściach.
- **Zaleta**: Całkowita eliminacja drgań (jittering) przy dużej liczbie jednostek.

---

## 4. Kluczowe Komponenty i Stałe

- **`ProjectileComponent`**: Posiada flagę `hasImpacted`. Gdy `true`, pocisk nie generuje nowych kolizji.
- **`DamageRequest`**: Komponent tymczasowy. Zawiera `damage` i `attackerId`. Usuwany przez `DamageSystem`.
- **`HealthComponent`**: Przechowuje `hp`, `maxHp` oraz flagi `isDead` i `isIndestructible`.
- **`DamageSystem.FATAL_DAMAGE` (-1)**: Specjalna wartość obrażeń wymuszająca natychmiastową śmierć (używana przy uderzeniach pocisków w przeszkody).
- **`DamageSystem.INDESTRUCTIBLE_HEALTH` (1M)**: Standardowa wartość punktów życia dla obiektów niezniszczalnych.

---

## 6. Ograniczenia systemu wizualnego (Decals)

System śladów (plamy krwi, ślady po kulach) opiera się na encjach typu `DECAL` z `DecalComponent`.

*   **Ograniczenie kolizji**: Ślady po kulach (`BULLET_HOLE`) są generowane w `CollisionSystem` poprzez wykrywanie kolizji z przeszkodami posiadającymi `ObstacleComponent`.
*   **Problem z TiledMap**: Obiekty na mapie pochodzące z warstwy Tiled (np. "walls") nie są encjami ECS i nie posiadają `ObstacleComponent`, dlatego pociski trafiające w te obiekty obecnie **nie generują śladów**. 
*   **Planowane obejście**: W przyszłości wymagana jest integracja `CollisionSystem` z `GameMap` lub automatyczna konwersja obiektów TiledMap na encje `ObstacleComponent` podczas ładowania poziomu.
*   **Ślady na jednostkach**: Ze względów estetycznych (uniknięcie "pływających" śladów na poruszających się jednostkach), ślady po kulach nie są generowane przy trafieniach w encje typu `ENEMY` lub `PLAYER`.
