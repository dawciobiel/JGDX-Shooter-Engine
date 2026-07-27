# Cykl dnia i nocy

Dokument opisuje konfigurowanie i działanie cyklu dnia i nocy. Cykl jest
w pełni data-driven, deklarowany per-mapa i domyślnie wyłączony — mapa, która
o nim nie mówi, zachowuje statyczne oświetlenie.

> Plan całego zadania (razem z pogodą) leży w
> [tasks/feature-weather-day-night.md](tasks/feature-weather-day-night.md).
> Schemat konfiguracji mapy: [schemas/map.schema.json](schemas/map.schema.json).

---

## 1. Model czasu

Czas doby jest znormalizowany do przedziału `[0..1)`:

```text
0.00  północ
0.25  wschód słońca
0.50  południe
0.75  zachód słońca
```

Wartości poza przedziałem są zawijane, więc `1.25` znaczy to samo co `0.25`,
a `-0.25` to `0.75`.

Tempo upływu czasu wynika z `dayLengthSeconds` — liczby **realnych** sekund
pełnej doby. Przy `dayLengthSeconds = 600` jedna sekunda gry to 2,4 minuty
czasu w świecie gry.

Zegar idzie tylko wtedy, gdy świat nie jest zamrożony: `TimeOfDaySystem` jest
zarejestrowany w `Engine`, więc pauza (pomoc pod **F1**, podsumowanie mapy,
dialog) zatrzymuje również porę dnia.

---

## 2. Konfiguracja

Sekcja `render.dayNight` w `assets/world/maps/<mapa>/data/config.json`:

```json
"render": {
  "ambientColor": { "r": 1.0, "g": 0.7, "b": 0.5, "a": 1.0, "brightness": 1.0 },
  "lightingEnabled": true,
  "dayNight": {
    "enabled": true,
    "dayLengthSeconds": 600,
    "startTime": 0.35,
    "keyframes": [
      { "time": 0.00, "r": 0.12, "g": 0.15, "b": 0.35, "brightness": 0.30 },
      { "time": 0.25, "r": 0.85, "g": 0.72, "b": 0.55, "brightness": 0.75 },
      { "time": 0.50, "r": 1.00, "g": 1.00, "b": 1.00, "brightness": 1.00 },
      { "time": 0.80, "r": 0.95, "g": 0.60, "b": 0.35, "brightness": 0.65 }
    ]
  }
}
```

Pola:

- `enabled` — bez tego (albo przy `false`) cykl nie powstaje i mapa zostaje na
  statycznym `ambientColor`.
- `dayLengthSeconds` — realne sekundy pełnej doby. Wartość niedodatnia zamraża
  zegar na `startTime` (przydatne, gdy chcesz „wieczną noc" bez ruchu).
- `startTime` — pora dnia, od której startuje mapa.
- `keyframes` — klatki kluczowe barwy; kolejność w pliku nie ma znaczenia,
  silnik sortuje je po `time`. Pusta lista = brak cyklu (ostrzeżenie w logu).

---

## 3. Kompozycja multiplikatywna

Klatka kluczowa nie zastępuje `ambientColor` mapy — **mnoży** go:

```text
ambient wynikowy = ambientColor mapy × klatka kluczowa
brightness       = brightness mapy × brightness klatki
```

Dzięki temu klimat mapy utrzymuje się przez całą dobę. Mapa z czerwonawym
`ambientColor` (`1.0/0.7/0.5`, np. Mars) pozostaje czerwonawa i w nocy, i
w południe — cykl steruje tylko tym, jak jasna i jak „zimna" jest scena.

Praktyczne konsekwencje:

- Klatka `1.0/1.0/1.0` przy `brightness 1.0` to „nie zmieniaj nic" — dobra
  wartość dla południa.
- Barwę nocy dobiera się jako **mnożnik**, nie jako docelowy kolor: żeby
  uzyskać chłodny granat, obniża się kanały R i G, a nie podnosi B.
- Jeśli mapa ma już ciemny `ambientColor`, cykl przyciemni ją jeszcze bardziej.
  Bazowy kolor mapy ustawia się jasno, a ściemnianie zostawia cyklowi.

---

## 4. Interpolacja i przejście przez północ

Między klatkami kluczowymi wartości są interpolowane liniowo. Klatki są
**cykliczne** — ostatnia przechodzi z powrotem w pierwszą przez północ, więc
w cyklu nie ma skoku:

```text
klatki:   0.00 (noc) ────► 0.50 (dzień) ────┐
             ▲                              │
             └──────── przez północ ◄────────┘
```

Przy jednej klatce kluczowej ambient jest stały (przydatne do zamrożenia
klimatu bez zmiany reszty konfiguracji). Dwie klatki o tym samym `time` nie
powodują dzielenia przez zero — wygrywa późniejsza.

---

## 5. Implementacja

| Element | Rola |
|---|---|
| `MapMetadata.RenderSettings.DayNight` | model konfiguracji (`enabled`, `dayLengthSeconds`, `startTime`, `keyframes`) |
| `AmbientKeyframe` | jedna klatka kluczowa (mnożniki barwy i jasności) |
| `DayNightCycle` | zegar (`advance`, `wrap`) i gradient (`sample`) — czysta logika, bez OpenGL |
| `TimeOfDayComponent` | stan cyklu na encji środowiska (`time`, `dayLengthSeconds`, `paused`, `cycle`) |
| `TimeOfDaySystem` | przesuwa czas i wpycha wynikowy ambient do `LightSystem` |
| `AmbientSettings` | rozstrzyga bazowy ambient (mapa vs `rendering.toml`) — baza dla mnożenia |

Cykl żyje na dedykowanej **encji środowiska**, tworzonej przez `PlayState`.
Dzięki temu późniejsze etapy (wyzwalacze pogody, zapis pory dnia w save)
sięgają po niego zwykłymi mechanizmami ECS, bez globalnego stanu w systemie.

`TimeOfDaySystem` nie odpytuje o encje co klatkę (zapytanie po komponentach
alokuje listę) — dostaje encję środowiska przy tworzeniu i czyta z niej
komponent. Próbkowanie gradientu zapisuje wynik do tablicy pola, więc na klatkę
nie ma żadnej alokacji.

---

## 6. Weryfikacja podczas developmentu

Gotowa mapa pokazowa: **`weather_rain_night_test`** (doba skrócona do 120 s,
dodatkowo deszcz) — wystarczy wskazać ją w `assets/data/configs/engine.toml`
(`[data.debug] startMap`).

Dla własnych prób nie trzeba czekać 10 minut na pełną dobę — wystarczy skrócić
`dayLengthSeconds` w konfiguracji mapy:

```json
"dayNight": { "enabled": true, "dayLengthSeconds": 20, "startTime": 0.0 }
```

Log na poziomie `DEBUG` przy wczytaniu mapy pokazuje, co silnik faktycznie
zrozumiał:

```text
Lighting for map <ścieżka>: AmbientSettings[r=..., g=..., b=..., a=..., brightness=..., lightingEnabled=true]
Day/night cycle for map <ścieżka>: start=0.0 dayLength=20.0s keyframes=4
```

Gdy `enabled: true`, ale lista klatek jest pusta, w logu pojawia się
ostrzeżenie i mapa zostaje na statycznym ambiencie.

---

## 7. Ograniczenia

- Cykl jest **per-mapa** — po przejściu do następnej mapy pora dnia startuje od
  jej własnego `startTime`. Ciągłość między mapami (pora dnia jako stan sesji)
  nie jest zaimplementowana.
- Pora dnia **nie jest zapisywana** w save — po wczytaniu stanu cykl startuje
  od `startTime` mapy.
- Cykl steruje wyłącznie światłem otoczenia. Nie wpływa na rozgrywkę (zasięg
  wykrycia AI itd.) ani nie zmienia teł czy pogody.
- Przy `render.lightingEnabled: false` cykl nie jest tworzony w ogóle — nie ma
  passu światła, którym mógłby sterować.
