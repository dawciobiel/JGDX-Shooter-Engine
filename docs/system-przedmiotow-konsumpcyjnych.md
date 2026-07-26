# System przedmiotów (pickup / drop / use)

Silnik obsługuje trzy operacje gracza na przedmiotach świata. Wszystkie klawisze są
konfigurowalne w `assets/data/configs/input.toml` (oraz `input.json`).

| Operacja | Akcja (`GameAction`) | Domyślny klawisz | System |
| :--- | :--- | :--- | :--- |
| Podnieś najbliższy przedmiot | `PICKUP_ITEM` | **G** | `ItemPickupSystem` |
| Upuść aktywną broń | `DROP_ITEM` | **H** | `ItemPickupSystem` |
| Użyj aktywnego przedmiotu | `USE_ITEM` | **C** | `UsableItemSystem` |
| Przełącz aktywny przedmiot | `ITEM_NEXT` | **X** | `UsableItemSystem` |

## Pickup i drop

- **Pickup** — `ItemPickupSystem` bierze najbliższy przedmiot w promieniu
  `PICKUP_RADIUS = 48` (wykrywanie przez odległość `TransformComponent`, **nie** przez
  collider). Podnoszone są encje z `WeaponComponent`, `AmmoPickupComponent`,
  `HealthPickupComponent` lub `UsableItemComponent`; pomijane są gracz, wrogowie,
  pociski i przedmioty przyczepione (`AttachedToComponent`).
- **Drop** — upuszcza **aktywną broń** przed graczem (`DROP_DISTANCE = 24`) jako encję
  do ponownego podniesienia; stan magazynka jest zachowywany, respawn przez
  `WeaponComponent.sourcePrefab`.

## Przedmioty konsumpcyjne (use)

Konsumpcyjne to **osobna kategoria** przedmiotów trzymanych w plecaku i aktywowanych
na żądanie. Instant health-pickupy (`HealthPickupComponent`) działają jak dotąd —
leczą natychmiast przy podniesieniu — i **nie** przechodzą przez ten system.

### Komponent `UsableItem`

Deklarowany data-driven na prefabie pickupa:

```json
"UsableItem": { "itemId": "medkit", "name": "Medkit", "effect": "HEAL", "magnitude": 25 }
```

| Pole | Typ | Opis |
| :--- | :--- | :--- |
| `itemId` | string | Klucz stackowania — przedmioty o tym samym `itemId` łączą się w jeden slot. |
| `name` | string | Nazwa (HUD / logi). |
| `effect` | string (enum) | Efekt użycia. Obecnie: `HEAL`. |
| `magnitude` | number | Siła efektu (dla `HEAL` — ilość przywracanego HP). |
| `consumedOnUse` | boolean | Czy użycie zdejmuje jedną sztukę (domyślnie `true`). |
| `icon` | string | (opcjonalne) Ikona slotu w HUD (region atlasu UI / ścieżka tekstury). |
| `color` | string | (opcjonalne) Kolor slotu (hex), gdy brak ikony. |

### Model ekwipunku

`InventoryComponent` przechowuje konsumpcyjne równolegle do broni i amunicji:

- `List<UsableItemComponent> items` — typy trzymane (jeden wpis na `itemId`),
- `Map<String,Integer> itemCounts` — liczba sztuk per `itemId`,
- `int currentItemIndex` — **aktywny slot** (analogicznie do `currentWeaponIndex`).

`ITEM_NEXT` cyklicznie przełącza aktywny slot; `USE_ITEM` aplikuje efekt aktywnego
przedmiotu i zdejmuje jedną sztukę (przy zerze slot znika). Użycie przy pełnym HP dla
`HEAL` nie marnuje przedmiotu — efekt nie zachodzi, więc sztuka nie jest zdejmowana.

### Tworzenie nowego konsumpcyjnego

1. Utwórz prefab wg konwencji `PICKUP_<nazwa>` (np. `PICKUP_medkit`), dziedzicząc po
   `entities/templates/base/pickup_default.json` (collider z `mask: NONE` — pickup nie
   koliduje fizycznie).
2. Dodaj komponent `UsableItem` z efektem i siłą.
3. Dodaj wizualizację (`ObjectRenderer` lub `Renderer` z atlasem).

Nowe efekty dodaje się przez rozszerzenie enuma `UsableItemComponent.Effect` oraz
gałęzi `applyEffect` w `UsableItemSystem`.

## HUD

Konsumpcyjne (oraz bronie i amunicja) pokazuje konfigurowalny hotbar — element `slot_list`
w `hud-layout.json` (`data_source`: `player.items` / `player.weapons` / `player.ammo`).
Ikonę slotu bierze z `UsableItem.icon`, a przy jej braku z `UsableItem.color`
(fallback: kolorowy box). Szczegóły: [hud-layout-guide.md](hud-layout-guide.md).

## Follow-up

- Dźwięk / feedback przy użyciu przedmiotu.
- Docelowe ikony przedmiotów (dziś medkit ma tylko kolor).
