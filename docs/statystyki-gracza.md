# Statystyki gracza (zabójstwa, śmierci, celność)

Podstawowe statystyki postępów gracza są przechowywane w komponencie
`ScoreComponent` (przypiętym do encji gracza) i aktualizowane przez zdarzenia
na `EventBus`. Statystyki są pokazywane na HUD w prawym górnym rogu ekranu.

## Przechowywane dane (`ScoreComponent`)

| Pole | Opis |
| --- | --- |
| `score` | Punkty (np. +100 za zabójstwo). |
| `kills` | Liczba zabitych przeciwników. |
| `deaths` | Liczba śmierci gracza. |
| `shotsFired` | Liczba oddanych strzałów (jeden na pociągnięcie spustu). |
| `shotsHit` | Liczba strzałów, które trafiły w cel (ograniczona przez `shotsFired`). |
| `wave` | Aktualna fala. |

Celność liczona jest metodą `getAccuracy()` jako `shotsHit / shotsFired`
(zwraca `0`, gdy nie oddano żadnego strzału). HUD prezentuje ją jako procent.

## Źródła zdarzeń

Statystyki aktualizuje `PlayerStatsSystem`, nasłuchując na:

- **`ShootEvent`** — gdy strzela gracz, zwiększa `shotsFired` (raz na pociągnięcie
  spustu, niezależnie od liczby pocisków/śrucin).
- **`HitEvent`** — gdy trafienie przypisane jest graczowi i ofiara posiada
  `HealthComponent` (i nie jest graczem), zwiększa `shotsHit`. Licznik jest
  ograniczony do `shotsFired`, dzięki czemu celność nigdy nie przekracza 100%
  (np. jeden strzał ze strzelby trafiający kilka celów liczy się jako jedno
  trafienie).
- **`DeathEvent`** — gdy ginie encja gracza, zwiększa `deaths`.

`kills` jest zliczany w `DamageSystem` w momencie śmierci przeciwnika z ręki
gracza (tam, gdzie naliczany jest też `score` i losowane są przedmioty).

## HUD

`UISystem` wyświetla pod `SCORE`/`WAVE` dodatkowe wiersze:

```
KILLS: <kills>  DEATHS: <deaths>
ACC: <celność>%
```
