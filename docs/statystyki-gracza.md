# Statystyki gracza (zabójstwa, śmierci, celność)

Podstawowe statystyki postępów gracza są przechowywane w komponencie
`PlayerStatsComponent`, który jest **zawsze** dodawany do encji gracza
(`EntityFactory.createPlayer`) — niezależnie od opcjonalnego trybu fal/punktacji
(`ScoreComponent`). Dzięki temu statystyki działają na każdej mapie. Są
pokazywane na HUD w lewym górnym rogu, pod paskiem HP.

## Przechowywane dane (`PlayerStatsComponent`)

### Per-weapon statistics

Statystyki są zbierane osobno dla każdej broni (po identyfikatorze `weaponId`):

| Pole (w `WeaponStats`) | Opis |
| --- | --- |
| `shotsFired` | Liczba oddanych strzałów tą bronią (jeden na pociągnięcie spustu). |
| `shotsHit` | Liczba strzałów, które trafiły w cel (ograniczona przez `shotsFired`). |
| `kills` | Liczba zabójstw zadanych tą bronią. |

### Globalne agregaty

`PlayerStatsComponent` udostępnia metody agregujące statystyki ze wszystkich broni:

| Metoda | Opis |
| --- | --- |
| `getKills()` | Suma zabójstw ze wszystkich broni. |
| `getShotsFired()` | Suma strzałów ze wszystkich broni. |
| `getShotsHit()` | Suma trafień ze wszystkich broni. |
| `getAccuracy()` | Celność ogólna jako `shotsHit / shotsFired` (zwraca `0`, gdy nie oddano żadnego strzału). |

Celność per broń jest dostępna przez `WeaponStats.getAccuracy()`.

> Uwaga: `ScoreComponent` (pola `score`, `kills`, `wave`) to osobny mechanizm
> trybu fal/punktacji, używany przez `WaveSystem`, i nie jest wymagany do
> działania statystyk gracza.

## Źródła zdarzeń

Statystyki aktualizuje `PlayerStatsSystem`, nasłuchując na `EventBus`:

- **`ShootEvent`** — gdy strzela gracz, zwiększa `shotsFired` dla danej broni (raz na pociągnięcie
  spustu, niezależnie od liczby pocisków/śrucin). Zdarzenie zawiera `weaponId`.
- **`HitEvent`** — gdy trafienie przypisane jest graczowi i ofiara posiada
  `HealthComponent` (i nie jest graczem), zwiększa `shotsHit` dla danej broni. Licznik jest
  ograniczony do `shotsFired`, dzięki czemu celność nigdy nie przekracza 100%
  (np. jeden strzał ze strzelby trafiający kilka celów liczy się jako jedno
  trafienie). Zdarzenie zawiera `weaponId`.
- **`DeathEvent`**:
  - gdy ginie encja gracza — zwiększa `deaths`;
  - gdy ginie nie-gracz (i nie jest pociskiem/obiektem niszczalnym) zabity przez
    gracza — zwiększa `kills` dla wszystkich broni (ponieważ `DeathEvent` nie zawiera `weaponId`).

## HUD

`UISystem` wyświetla w lewym górnym rogu, pod paskiem HP:

```text
KILLS: <getKills()>   DEATHS: <deaths>
ACCURACY: <celność>%
```

## Struktura danych

```java
public class PlayerStatsComponent {
    public final Map<String, WeaponStats> weaponStats = new HashMap<>();
    public int deaths = 0;
    
    public WeaponStats getWeaponStats(String weaponId) {
        return weaponStats.computeIfAbsent(weaponId, k -> new WeaponStats());
    }
    
    public int getKills() {
        return weaponStats.values().stream().mapToInt(s -> s.kills).sum();
    }
    // ... inne metody agregujące
}

public class WeaponStats {
    public int shotsFired = 0;
    public int shotsHit = 0;
    public int kills = 0;
    
    public float getAccuracy() {
        return shotsFired <= 0 ? 0f : (float) shotsHit / shotsFired;
    }
}
```
