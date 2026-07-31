# System przejścia między mapami (MapCompletionSystem)

## Koncepcja

Gracz przechodzi z jednej mapy do kolejnej po spełnieniu określonych warunków **i** wejściu do
strefy wyjścia (`EXIT_ZONE`). Przejście **zawsze** wymaga fizycznego wejścia gracza do strefy
wyjścia — nigdy nie następuje automatycznie.

## Konfiguracja mapy

W pliku konfiguracyjnym mapy (V2: `config.json` / V1: `data/config.json`) dodaj blok `completion`:

```jsonc
{
  "version": "2.0.0",
  "mapId": "level_01",
  "displayName": "Mission One",
  // ... render, gameplay, audio ...
  "completion": {
    "conditions": [
      { "type": "KILL_ALL_ENEMIES" },
      { "type": "REACH_ZONE", "zoneId": "checkpoint_alpha" }
    ],
    "requireAll": false,
    "nextMap": "level_02",
    "exitZoneId": "exit_north"
  }
}
```

## Warunki (conditions)

| Typ | Opis | Parametry |
| ----- | ------ | ----------- |
| `KILL_ALL_ENEMIES` | Wszystkie encje AI na mapie muszą być martwe (hp <= 0 lub isDead). | brak |
| `REACH_ZONE` | Gracz musi wejść w strefę trigger o podanym ID. | `zoneId` |
| `COLLECT_ITEMS` | (Przyszłe rozszerzenie) Gracz musi zebrać określone przedmioty. | `items`, `count` |

## Logika łączenia warunków

- `requireAll: false` (domyślnie) — tryb **OR**: wystarczy spełnić **jeden** z warunków.
- `requireAll: true` — tryb **AND**: **wszystkie** warunki muszą być spełnione.

## Strefa wyjścia (EXIT_ZONE)

Strefa wyjścia to encja na mapie z komponentem `TriggerComponent`:

```json
{
  "role": "TRIGGER",
  "prefabPath": null,
  "x": 500, "y": 100,
  "properties": {
    "type": "EXIT_ZONE",
    "value": "exit_north",
    "oneShot": true
  }
}
```

- `type`: `EXIT_ZONE` — specjalny typ triggera rozpoznawany przez system.
- `value`: identyfikator strefy — musi odpowiadać `exitZoneId` z konfiguracji completion.
- `oneShot`: zalecane `true` (przejście następuje raz).

## Przepływ

```text
Frame loop:
  1. TriggerSystem → wykrywa kolizję gracza z EXIT_ZONE → publikuje TriggerEvent(EXIT_ZONE, value, ENTER/EXIT)
  2. MapCompletionSystem:
     - Nasłuchuje TriggerEvent → ustawia playerInExitZone = true/false
     - Każdą klatkę sprawdza warunki (KILL_ALL_ENEMIES liczy żywych AI)
     - Gdy conditions spełnione AND playerInExitZone → publikuje MapCompletedEvent(nextMap)
  3. PlayState → obsługuje MapCompletedEvent → zamraża świat, pokazuje podsumowanie
     → SPACE → LoadingState(nextMap) albo MenuState, gdy nextMap == null
```

## Ekran podsumowania

Bieg kończy się na jeden z dwóch sposobów i **oba** pokazują to samo podsumowanie:

| Zakończenie | Nagłówek | Stopka |
| --- | --- | --- |
| mapa ukończona, jest następna | `MAP COMPLETE!` | `Press SPACE to continue` |
| mapa ukończona, nie ma następnej | `GAME COMPLETE!` | `Press SPACE to continue` |
| gracz zginął | `GAME OVER!` | `Press SPACE to restart` |

Środek jest wspólny — `Score` (wynik sesji, przenoszony między mapami), `Kills`
i `Accuracy` z `PlayerStatsComponent`. Tekst składa `RunSummary`
(`pl.shooter.engine.hud`), poza `PlayState`, bo `PlayState` wymaga kontekstu
OpenGL i nie da się go pokryć testem. Ekran śmierci przez długi czas był gołym
jednolinijkowcem właśnie dlatego, że nikt go nie sprawdzał —
`RunSummaryTest` pilnuje teraz parytetu obu zakończeń.

Oba zakończenia **zamrażają świat** (`Engine.setPaused(true)`). Bez tego systemy
rozgrywki chodzą dalej za komunikatem: przeciwnicy nadal atakują zwłoki,
spawnery nadal spawnują, a zwłoki gracza znikają w trakcie czytania
podsumowania (`RenderSystem` wygasza je po `deathTimer`). Pauza nie wyłącza
`UISystem`, `RenderSystem` ani `DialogueInputSystem`, więc komunikat i obraz
zostają na ekranie. Flaga nie wycieka do następnego biegu, bo `LoadingState`
tworzy nowy `Engine`.

## Przypadki szczególne

- **Brak warunku (conditions = [])**: wystarczy wejść do strefy wyjścia.
- **Brak `nextMap`**: wyświetla `GAME COMPLETE!` i traktuje grę jako zakończoną — SPACE wraca do menu
  i zeruje wynik sesji.
- **Brak `completion` w configu mapy**: system nie jest rejestrowany, mapa działa bez warunków przejścia (sandbox/tryb testowy).
- **Spawner/WaveSystem + KILL_ALL_ENEMIES**: warunek sprawdza AKTUALNIE żywych wrogów. Jeśli spawner
  generuje nieskończenie, warunek nigdy nie będzie spełniony — projektant mapy musi to uwzględnić
  (np. użyć skończonej puli spawnerów).

## Klasy

| Klasa | Odpowiedzialność |
| ------- | ------------------ |
| `MapCompletionConfig` | Model konfiguracji (warunki, requireAll, nextMap, exitZoneId) |
| `MapCompletionSystem` | Ewaluacja warunków + nasłuchiwanie TriggerEvent, publikacja MapCompletedEvent |
| `MapCompletedEvent` | Zdarzenie informujące o ukończeniu mapy |
| `TriggerComponent.TriggerType.EXIT_ZONE` | Nowy typ triggera — strefa wyjścia |
| `TriggerEvent.Type.EXIT_ZONE` | Typ zdarzenia triggera dla stref wyjścia |
| `RunSummary` | Składanie tekstu podsumowania — wspólne dla ukończenia mapy i śmierci gracza |
