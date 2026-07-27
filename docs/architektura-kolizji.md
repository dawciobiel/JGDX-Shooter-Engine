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

## 3. Filtrowanie Kolizji (Warstwy i Maski)

W celu precyzyjnego zarządzania interakcjami (np. aby pociski gracza nie niszczyły się nawzajem),
silnik wykorzystuje system **kategorii (category)** oraz **masek (mask)** oparty na operacjach
bitowych.

### A. Kategorie Kolizji (`CollisionLayers`)

Każdy obiekt należy do jednej kategorii (potęga liczby 2):

| Kategoria | Wartość | Opis |
| :--- | :--- | :--- |
| `WALL` | 1 | Ściany i przeszkody statyczne. |
| `PLAYER` | 2 | Postać sterowana przez gracza. |
| `ENEMY` | 4 | Jednostki przeciwników. |
| `PLAYER_PROJ` | 8 | Pociski wystrzelone przez gracza. |
| `ENEMY_PROJ` | 16 | Pociski wystrzelone przez wrogów. |
| `PICKUP` | 32 | Przedmioty do podniesienia. |
| `TRIGGER` | 64 | Strefy akcji (np. zmiana muzyki). |

### B. Mechanizm Maskowania

Kolizja następuje tylko wtedy, gdy:
`(ColliderA.mask & ColliderB.category) != 0` **ORAZ** `(ColliderB.mask & ColliderA.category) != 0`.

**Przykłady konfiguracji:**

- **Pocisk Gracza**: `category: PLAYER_PROJ`, `mask: ["ENEMY", "WALL"]`.
  - *Efekt*: Przenika przez gracza i inne pociski gracza.
- **Gracz**: `category: PLAYER`, `mask: ["WALL", "ENEMY", "ENEMY_PROJ", "PICKUP"]`.
  - *Efekt*: Nie koliduje z własnymi pociskami, ale uderza w ściany.
- **Pickup**: `category: PICKUP`, `mask: NONE` (ustawione w szablonie `entities/templates/base/pickup_default.json`).
  - *Efekt*: Pickup **nie ma kolizji fizycznej z niczym** — gracz i wrogowie go nie przepychają po
    mapie, a pociski przez niego przelatują (nie zatrzymują się). Ponieważ maska jest bidirectional,
    `mask: NONE` po stronie pickupa pomija każdą parę z jego udziałem, niezależnie od maski drugiego
    obiektu.
  - *Podnoszenie*: odbywa się przez **proximity** (`ItemPickupSystem`, promień
    `PICKUP_RADIUS = 48`), a **nie** przez kolizję collidera — dlatego wyłączenie kolizji nie wpływa na zbieranie
    przedmiotów. Bit `PICKUP` obecny w maskach innych obiektów (np. gracza) jest w praktyce
    nieużywany i pozostaje jedynie jako ślad wcześniejszego podejścia.

### C. Konfiguracja w JSON

Pola te definiuje się w komponencie `Collider`:

```json
"Collider": {
  "radius": 12,
  "dynamic": false,
  "category": "PLAYER_PROJ",
  "mask": ["WALL", "ENEMY"] 
}
```

Jeśli `dynamic` jest ustawione na `true` (wartość domyślna), `EntityFactory` automatycznie przypisze
kategorie i maski dla pocisków, ignorując powyższe wartości. Ustawienie `dynamic: false` pozwala na
ręczne nadpisanie tych ustawień.

---

## 4. Specyficzne Scenariusze Kolizji

### A. Pocisk vs Pocisk

Dzięki systemowi masek, pociski tego samego typu (np. gracza) mają ustawioną maskę ignorującą własną
kategorię (`PLAYER_PROJ`). Rozwiązuje to problem wzajemnego niszczenia się pocisków, np. płomieni w
miotaczu ognia.

**Automatyzacja:**
W `EntityFactory.createProjectile` kategorie i maski dla pocisków są przypisywane dynamicznie w zależności od właściciela (`ownerId`):

- **Pocisk Gracza (`PLAYER_PROJ`)**: Automatycznie maskuje `WALL` oraz `ENEMY`.
- **Pocisk Wroga (`ENEMY_PROJ`)**: Automatycznie maskuje `WALL` oraz `PLAYER`.

Pozwala to na uproszczenie plików konfiguracyjnych pocisków w JSON, gdyż system dba o poprawne filtrowanie przy ich tworzeniu.

- **`ProjectileComponent`**: Posiada flagę `hasImpacted`. Gdy `true`, pocisk nie generuje nowych kolizji.
- **`DamageRequest`**: Komponent tymczasowy. Zawiera `damage` i `attackerId`. Usuwany przez `DamageSystem`.
- **`HealthComponent`**: Przechowuje `hp`, `maxHp` oraz flagi `isDead` i `isIndestructible`.
- **`DamageSystem.FATAL_DAMAGE` (-1)**: Specjalna wartość obrażeń wymuszająca natychmiastową śmierć (używana przy uderzeniach pocisków w przeszkody).
- **`DamageSystem.INDESTRUCTIBLE_HEALTH` (1M)**: Standardowa wartość punktów życia dla obiektów niezniszczalnych.

---

## 6. Ograniczenia systemu wizualnego (Decals)

System śladów (plamy krwi, ślady po kulach) opiera się na encjach typu `DECAL` z `DecalComponent`.

- **Ograniczenie kolizji**: Ślady po kulach (`BULLET_HOLE`) są generowane w `CollisionSystem` poprzez wykrywanie kolizji z przeszkodami posiadającymi `ObstacleComponent`.
- **Problem z TiledMap**: Obiekty na mapie pochodzące z warstwy Tiled (np. "walls") nie są encjami
  ECS i nie posiadają `ObstacleComponent`, dlatego pociski trafiające w te obiekty obecnie **nie
  generują śladów**.
- **Planowane obejście**: W przyszłości wymagana jest integracja `CollisionSystem` z `GameMap` lub
  automatyczna konwersja obiektów TiledMap na encje `ObstacleComponent` podczas ładowania poziomu.
- **Ślady na jednostkach**: Ze względów estetycznych (uniknięcie "pływających" śladów na
  poruszających się jednostkach), ślady po kulach nie są generowane przy trafieniach w encje typu
  `ENEMY` lub `PLAYER`.
