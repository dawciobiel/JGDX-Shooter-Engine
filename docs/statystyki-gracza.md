# Statystyki gracza (zabójstwa, śmierci, celność)

Podstawowe statystyki postępów gracza są przechowywane w komponencie
`PlayerStatsComponent`, który jest **zawsze** dodawany do encji gracza
(`EntityFactory.createPlayer`) — niezależnie od opcjonalnego trybu fal/punktacji
(`ScoreComponent`). Dzięki temu statystyki działają na każdej mapie. Są
pokazywane na HUD w lewym górnym rogu, pod paskiem HP.

## Przechowywane dane (`PlayerStatsComponent`)

| Pole | Opis |
| --- | --- |
| `kills` | Liczba zabitych przeciwników. |
| `deaths` | Liczba śmierci gracza. |
| `shotsFired` | Liczba oddanych strzałów (jeden na pociągnięcie spustu). |
| `shotsHit` | Liczba strzałów, które trafiły w cel (ograniczona przez `shotsFired`). |

Celność liczona jest metodą `getAccuracy()` jako `shotsHit / shotsFired`
(zwraca `0`, gdy nie oddano żadnego strzału). HUD prezentuje ją jako procent.

> Uwaga: `ScoreComponent` (pola `score`, `kills`, `wave`) to osobny mechanizm
> trybu fal/punktacji, używany przez `WaveSystem`, i nie jest wymagany do
> działania statystyk gracza.

## Źródła zdarzeń

Statystyki aktualizuje `PlayerStatsSystem`, nasłuchując na `EventBus`:

- **`ShootEvent`** — gdy strzela gracz, zwiększa `shotsFired` (raz na pociągnięcie
  spustu, niezależnie od liczby pocisków/śrucin).
- **`HitEvent`** — gdy trafienie przypisane jest graczowi i ofiara posiada
  `HealthComponent` (i nie jest graczem), zwiększa `shotsHit`. Licznik jest
  ograniczony do `shotsFired`, dzięki czemu celność nigdy nie przekracza 100%
  (np. jeden strzał ze strzelby trafiający kilka celów liczy się jako jedno
  trafienie).
- **`DeathEvent`**:
  - gdy ginie encja gracza — zwiększa `deaths`;
  - gdy ginie nie-gracz (i nie jest pociskiem/obiektem niszczalnym) zabity przez
    gracza — zwiększa `kills`.

## HUD

`UISystem` wyświetla w lewym górnym rogu, pod paskiem HP:

```
KILLS: <kills>   DEATHS: <deaths>
ACCURACY: <celność>%
```
