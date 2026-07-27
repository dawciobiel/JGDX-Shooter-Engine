# System Spawnowania Przeciwników (Enemy Spawning System)

System spawnowania w silniku JGDX-Shooter pozwala na dynamiczne i kontrolowane wprowadzanie nowych
jednostek (głównie przeciwników) do świata gry. Architektura opiera się na komponencie
`SpawnerComponent` oraz dedykowanym systemie `SpawningSystem`.

---

## 1. Typy Spawnowania

System obsługuje trzy główne strategie rozmieszczania jednostek:

| Typ (`type`) | Opis | Zastosowanie |
| :--- | :--- | :--- |
| `POINT` | Jednostki pojawiają się dokładnie w punkcie, w którym znajduje się spawner. | Stałe punkty wejścia, np. drzwi, włazy. |
| `REGION` | Jednostki pojawiają się w losowym miejscu wewnątrz prostokątnego obszaru zdefiniowanego w Tiled. | Strefy zagrożenia, lasy, cmentarze. |
| `RANDOM_NEAR_PLAYER` | Jednostki pojawiają się w losowym miejscu wokół gracza (z zachowaniem promienia min/max i sprawdzaniem kolizji z mapą). | Dynamiczne fale goniące gracza, mechanika "survival". |

---

## 2. Konfiguracja w edytorze Tiled

Aby dodać spawner na mapie, należy stworzyć obiekt typu **Rectangle** na warstwie obiektów (zazwyczaj `entities`) i ustawić mu odpowiednie właściwości.

### Wymagane właściwości

- **`role`**: `SPAWNER` (Kluczowe dla `TiledMapLoader`)
- **`type`**: `POINT`, `REGION` lub `RANDOM_NEAR_PLAYER`

### Opcjonalne właściwości (Custom Properties)

- **`enemyPool`** (String): Lista ścieżek do prefabów oddzielona przecinkami.
  - *Przykład:* `entities/prefabs/ENEMY_zombie_runner/config.json,entities/prefabs/ENEMY_zombie_shambler/config.json`
- **`interval`** (Float): Czas w sekundach między kolejnymi próbami spawnu (domyślnie `5.0`).
- **`maxActive`** (Int): Maksymalna liczba żywych jednostek przypisanych do tego spawnera. Jeśli limit zostanie osiągnięty, spawner czeka, aż któraś jednostka zginie.
- **`totalToSpawn`** (Int): Całkowity limit jednostek, które ten spawner może stworzyć. Po osiągnięciu limitu spawner wyłącza się (`-1` dla nieskończoności).
- **`minWave`** (Int): Numer fali, od której spawner staje się aktywny (zintegrowane z `WaveSystem`).

---

## 3. Szczegóły Techniczne (ECS)

### SpawnerComponent

Przechowuje stan i konfigurację spawnera:

- `activeSpawnedEntities`: Lista ID (Integer) jednostek, które aktualnie żyją i zostały stworzone przez ten spawner.
- `timer`: Licznik czasu narastający do wartości `interval`.
- `width` / `height`: Pobierane automatycznie z rozmiaru obiektu w Tiled (używane w typie `REGION`).

### SpawningSystem

- Aktualizuje timery wszystkich aktywnych spawnerów.
- Reaguje na `DeathEvent`, aby usuwać martwe jednostki z listy `activeSpawnedEntities` (zwalnianie miejsca w limicie `maxActive`).
- Wykorzystuje `MapService` do sprawdzania, czy wylosowany punkt w typie `RANDOM_NEAR_PLAYER` jest przejezdny (`isWalkable`).

---

## 4. Przykład Integracji z WaveSystem

Systemy działają równolegle. `WaveSystem` zarządza globalnym numerem fali i postępem gry (np.
inkrementacja fali po zabiciu X przeciwników), natomiast `SpawningSystem` czyta numer fali z
komponentu `ScoreComponent` gracza i aktywuje odpowiednie spawnowania na mapie.

Dzięki temu można projektować mapy, gdzie:

1. W fali 1 działają tylko małe spawnowania punktowe.
2. W fali 5 aktywują się duże strefy `REGION` na obrzeżach mapy.
3. W fali 10 włącza się globalny spawner `RANDOM_NEAR_PLAYER`, który nie daje graczowi odpocząć.
