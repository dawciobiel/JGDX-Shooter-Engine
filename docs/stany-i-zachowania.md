# Dokumentacja: Stany i Zachowania Jednostek

Dokument opisuje logiczne i wizualne stany, w jakich mogą znajdować się encje w silniku JGDX-Shooter.

---

## 1. Stany Animacji (Visual States)

Używane przez `AnimationSystem` oraz `CharacterRenderer` do określenia sposobu wyświetlania encji.

| Stan | Opis | Zachowanie Proceduralne |
| :--- | :--- | :--- |
| `IDLE` | Spoczynek jednostki. | Statyczny kształt. |
| `MOVE` | Poruszanie się (wejście w ruch). | Efekt "bobbing" (kołysanie). |
| `SHOOT` | Użycie broni palnej/dystansowej. | Efekt "pulse" (pulsowanie rozmiaru). |
| `MELEE` | Atak wręcz. | Dynamiczne wysunięcie kształtu. |
| `HIT` | Reakcja na trafienie. | Zmiana koloru / odrzut. |
| `DIE` | Moment śmierci. | Zanikanie (alpha fading). |

## 2. Zachowania AI (AI Behaviors)

**Usunięte 2026-08-03.** Tryby `STATIONARY`, `CHASE` i `WANDER` mieszkały w `AIComponent.behavior`
i obsługiwał je `AISystem`. Drzewa behawioralne przejęły decyzje prefab po prefabie, aż każdy wróg
dostał drzewo — a `AISystem` pomijał każdą encję z drzewem, więc nie została mu ani jedna encja do
obsługi. Klasa i enum zostały wycięte razem z siedmioma innymi polami `AIComponent`, które
duplikowały `VelocityComponent`, `MeleeTraitComponent` i `MovementTraitComponent`.

Zachowanie ruchu opisują dziś pliki `.tree` — patrz [behavior-trees.md](behavior-trees.md), gdzie
jest też tabela „kto używa którego drzewa". W `AIComponent` został wyłącznie `detectRange` (czyta go
`CanSeePlayer`) oraz stan ścieżki dla `PathfindingSystem` i `FollowPathAction`.

## 3. Decyzje Taktyczne (AI Actions)

Podejmowane dynamicznie przez `DecisionSystem` na podstawie dystansu do gracza (`minRange`, `maxRange`).

* **`SHOOT`**: Aktywowane, gdy gracz jest w zasięgu wzroku i broni.
* **`MELEE`**: Aktywowane w bezpośrednim kontakcie.
* **`CHASE`**: Aktywowane, gdy gracz jest zbyt daleko, by strzelić lub uderzyć.
* **`FLEE`**: Aktywowane, gdy jednostka ma mało HP (zależnie od typu AI).

## 4. Tryby Pocisków (Projectile Behaviors)

Określają fizykę pocisku zdefiniowaną w `ProjectileComponent`.

* **`STANDARD`**: Jedno trafienie = koniec życia pocisku.
* **`PIERCING`**: Przebija jednostki (zadaje obrażenia wielu celom), niszczy się na ścianie.
* **`BOUNCING`**: Odbija się od ścian (wykorzystuje `bounceDamping` i `maxBounces`).
* **`EXPLODING`**: Powoduje eksplozję obszarową przy trafieniu.
* **`SPLITTING`**: Rozpada się na mniejsze pociski po uderzeniu.

---

## 5. Efekty Statusu (Status Effects)

Efekty nakładane na encje czasowo, przetwarzane przez dedykowane systemy.

* **`BURNING`** (przetwarzane przez `BurningSystem`):
  * **Opis**: Zadaje obrażenia w czasie (DoT).
  * **Parametry**: `damagePerSecond` (obrażenia na sekundę), `duration` (czas trwania).
  * **Działanie**: Co klatkę akumuluje obrażenia; po przekroczeniu 1.0 jednostki nakłada `DamageRequest`.

## 6. Stany Logiczne (Component States)

Flagi runtime sterujące logiką systemów.

* **`isDead`** (`HealthComponent`): Jednostka jest martwa. Pomijana przez systemy AI i Kolizji.
* **`isReloading`** (`WeaponComponent`): Trwa odliczanie `reloadTimer`. Blokuje możliwość strzału.
* **`invincible`**: Ignorowanie wszelkich `DamageRequest`.
* **`hasImpacted`**: Flaga zapobiegająca wielokrotnemu przetwarzaniu kolizji pocisku w jednej klatce.

## 6. Mapowanie Dźwięków (Audio Actions)

Zdefiniowane w `SoundComponent.java`. Określają, które zdarzenie systemowe wyzwala dany plik dźwiękowy.

| Akcja | Kiedy występuje? |
| :--- | :--- |
| `SHOOT` | W momencie pomyślnego oddania strzału przez jednostkę. |
| `HIT` | W momencie otrzymania obrażeń przez encję. |
| `DEATH` | Jednorazowo przy zmianie stanu `isDead` na true. |
| `WALK` | Podczas trwania stanu animacji `MOVE`. |
| `EMPTY_CLICK` | Próba strzału przy pustym magazynku i braku amunicji w ekwipunku. |
| `PICKUP` | Podniesienie przedmiotu (apteczka, amunicja). |

## 7. Stany Interakcji i Środowiska (Environmental Triggers)

Używane przez `TriggerSystem` do obsługi stref na mapie.

* **`activated`**: Czy trigger (typu `oneShot`) został już wykonany.
* **`isPlayerInside`**: Czy gracz znajduje się obecnie wewnątrz kolidera triggera.
* **Typy akcji triggerów**: `AMBIENT_PLAY/STOP`, `MUSIC_PLAY/STOP`, `MESSAGE` (wyświetlenie tekstu), `TRAP` (obrażenia).

## 8. Trwałość Stanu Śmierci (Death Persistence)

Określa co dzieje się z jednostką po wystąpieniu stanu `DIE`.

* **Corpse State**: Jeśli `corpseDuration > 0`, jednostka pozostaje na mapie jako zwłoki przez określony czas, po czym encja jest usuwana.
* **Permanent Corpse**: Jeśli `corpseStayPermanent` jest true, jednostka nigdy nie znika.
* **Blood State**: Jeśli `hasBlood` jest true, w punkcie śmierci generowany jest decal (plama krwi) o czasie trwania `bloodDecalDuration`.
