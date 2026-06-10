# Dokumentacja Systemu Behavior Trees (Drzewa Zachowań)

Silnik JGDX-Shooter wykorzystuje system Drzew Zachowań (BT) do definiowania zaawansowanej sztucznej inteligencji. Pozwala to na tworzenie złożonych zachowań bez modyfikacji kodu źródłowego silnika.

## 🚀 Podstawowe Pojęcia

### 1. Blackboard (Tablica wiedzy)
Każda jednostka posiada własną pamięć (Local Blackboard) oraz dostęp do wspólnej bazy wiedzy (Global Blackboard). Przechowuje tam informacje o aktualnym celu, ostatnio widzianej pozycji gracza czy punktach do zbadania.

### 2. Pliki `.tree`
Pliki tekstowe definiujące strukturę drzewa. Składają się z importów węzłów oraz struktury hierarchicznej (root -> selector/sequence -> akcje/warunki).

## 🛠 Dostępne Węzły (Nodes)

### Warunki (Conditions)
| Nazwa | Parametry | Opis |
| :--- | :--- | :--- |
| `canSeePlayer` | - | Sukces, jeśli gracz jest w zasięgu wzroku (`detectRange`). |
| `isHealthLow` | `threshold` | Sukces, jeśli HP jednostki spadnie poniżej progu. |
| `isWithinRange` | `min`, `max` | Sukces, jeśli dystans do celu jest w podanym przedziale. |
| `hasInvestigationPos`| - | Sukces, jeśli jednostka została zaalarmowana o pozycji gracza. |

### Akcje (Actions)
| Nazwa | Parametry | Opis |
| :--- | :--- | :--- |
| `wander` | - | Bezcelowe błądzenie po mapie. |
| `chasePlayer` | - | Ściganie aktualnego celu. |
| `flee` | - | Ucieczka od aktualnego celu. |
| `shoot` | - | Oddanie strzału w stronę celu (wymaga `WeaponComponent`). |
| `melee` | - | Atak wręcz (wymaga `MeleeTrait`). |
| `alertAllies` | `range` | Wysyła informację o pozycji gracza do sojuszników w promieniu `range`. |
| `investigate` | `speed` | Udaje się do miejsca ostatniego alarmu. |

## 📝 Format pliku .tree

Każdy plik musi zaczynać się od importów klas Javy, które realizują logikę:

```text
import canSeePlayer:"pl.shooter.engine.ai.btree.conditions.CanSeePlayer"
# ... reszta importów

root
  selector
    sequence
      canSeePlayer
      chasePlayer
    wander
```

## ⚙️ Integracja z Prefabami

Aby podpiąć drzewo do jednostki, dodaj komponent `BehaviorTree` w jej pliku `config.json`:

```json
"BehaviorTree": {
  "treePath": "entities/ai/moje_drzewo.tree"
}
```
