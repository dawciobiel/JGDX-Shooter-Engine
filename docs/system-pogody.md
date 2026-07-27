# System pogody

Dokument opisuje konfigurowanie i działanie efektów pogodowych: deszczu, śniegu
i mgły. Pogoda jest data-driven, deklarowana per-mapa i domyślnie wyłączona —
mapa, która o niej nie mówi, nie płaci ani za symulację, ani za rysowanie.

> Cykl dnia i nocy opisuje [system-cyklu-dnia-i-nocy.md](system-cyklu-dnia-i-nocy.md).
> Plan całego zadania: [tasks/feature-weather-day-night.md](tasks/feature-weather-day-night.md).
> Schemat konfiguracji mapy: [schemas/map.schema.json](schemas/map.schema.json).

---

## 1. Konfiguracja

Sekcja `render.weather` w `assets/world/maps/<mapa>/data/config.json`:

```json
"render": {
  "weather": {
    "type": "RAIN",
    "intensity": 0.7,
    "windX": -60.0,
    "windY": 0.0,
    "maxParticles": 1500
  }
}
```

Mgła konfiguruje dodatkowo barwę i gęstość:

```json
"render": {
  "weather": {
    "type": "FOG",
    "intensity": 0.8,
    "fog": { "r": 0.72, "g": 0.75, "b": 0.80, "density": 0.55 }
  }
}
```

Pola:

- `type` — `NONE` (domyślnie), `RAIN`, `SNOW`, `FOG`.
- `intensity` — `[0..1]`. Przy opadach skaluje liczbę aktywnych cząstek, przy
  mgle jej krycie. `0` znaczy „nic nie widać", nawet gdy typ jest ustawiony.
- `windX` — wiatr poziomy w pikselach na sekundę; wartość ujemna wieje w lewo.
  Pochyla smugi deszczu i znosi śnieg na boki.
- `windY` — wiatr pionowy, dodawany do prędkości spadania.
- `maxParticles` — rozmiar puli cząstek, alokowanej raz przy wczytaniu mapy.
  To **sufit wydajnościowy**: `intensity` uaktywnia tylko część puli.
- `fog.r/g/b` — barwa zamglenia; `fog.density` — krycie przy `intensity = 1`
  (rysowane krycie to `density × intensity`).

---

## 2. Gdzie pogoda jest rysowana

To nie jest szczegół implementacyjny, a decyzja o wyglądzie:

```text
scena → [deszcz / śnieg] → bufor sceny → pass światła → [mgła] → ekran
```

- **Opady rysują się wewnątrz bufora sceny**, czyli **przed** passem światła.
  Dzięki temu nocny ambient przyciemnia je razem z całym światem — deszcz
  o północy nie świeci jaśniej niż ziemia, po której pada.
- **Mgła rysuje się po passie światła**, jako jeden półprzezroczysty quad na
  cały ekran. Gdyby siedziała w buforze sceny, noc by ją wygasiła, a realne
  zamglenie w nocy nadal rozprasza światło. Ten wybór oszczędza też shader:
  `lighting.frag` pozostaje nietknięty, a mgła to jedno wywołanie rysowania.

HUD i komunikaty są rysowane po wszystkim, więc pogoda ich nie zasłania ani
nie przyciemnia.

---

## 3. Dlaczego cząstki nie są encjami ECS

Silnik ma komponent `Particle` i `ParticleUpdateSystem`, ale burza to tysiące
cząstek na klatkę. Encja na kroplę oznaczałaby ciągłe tworzenie i usuwanie encji
oraz wyszukiwanie komponentów — koszt wielokrotnie większy niż samo rysowanie,
w gorącej pętli klatki.

Zamiast tego `WeatherField` trzyma **pulę o stałym rozmiarze** w tablicach
`float`. Cząstka, która wyjdzie za ekran, jest przestawiana, nigdy nie
usuwana — działająca symulacja nie alokuje **niczego**. Tekstury smugi i płatka
są generowane proceduralnie z `Pixmap` przy starcie (jak gradient w
`LightSystem`), więc efekt nie potrzebuje żadnych plików graficznych.

---

## 4. Dźwięk

Pogoda może grać pętlę ambientową; jednorazowe grzmoty idą osobną, już istniejącą
drogą.

```json
"render": {
  "weather": {
    "type": "RAIN",
    "intensity": 0.7,
    "audio": { "loop": "audio/ambience/weather/rain_loop.wav", "volume": 0.6 }
  }
}
```

- `audio.loop` — ścieżka do pętli (rozwiązywana wprost albo względem katalogu
  `assets/`). Brak wartości = pogoda jest cicha; wizualia działają niezależnie.
- `audio.volume` — głośność przy `intensity = 1`. Grana głośność to
  `volume × intensity`, więc mżawka jest cicha, a ulewa pełna.

Zachowanie:

- Zmiana `intensity` w runtime **reguluje głośność działającej pętli**, a nie
  restartuje jej — restart dawałby słyszalny klik przy każdej zmianie.
- `type: NONE`, `intensity 0` albo brak `audio.loop` zatrzymuje pętlę.
- Pętla pogody jest prowadzona **osobno** od `soundscape` i dźwięków terenu, więc
  wyzwalacz `AMBIENT_STOP` w strefie mapy jej nie wycisza.

**Grzmoty i pojedyncze odgłosy** deklaruje się w `audio.soundscape.randomEvents`
(mechanizm losowych zdarzeń istniał wcześniej), a nie w sekcji pogody:

```json
"audio": {
  "soundscape": {
    "randomEvents": [
      { "path": "audio/ambience/weather/thunder_1.wav", "minInterval": 12, "maxInterval": 40, "volume": 0.8 }
    ]
  }
}
```

> **Stan zasobów:** w repozytorium nie ma jeszcze nagrań deszczu, wiatru ani
> grzmotów — `assets/audio/ambience/` zawiera tylko `generic.wav`
> i `generic_loop.wav`. Mechanizm jest gotowy i przetestowany, ale mapy pokazowe
> są celowo ciche, dopóki pliki nie zostaną dodane (zadanie w `tasks.md`).

### Konwencja nazw plików dźwiękowych

Przy pogodzie silnik **nie narzuca nazw** — ścieżka pochodzi z konfiguracji mapy.
Dla porównania dźwięki terenu mają nazwy zaszyte w `AmbientSoundSystem`
(`water_loop.wav`, `mud_loop.wav`, `metal_loop.wav`, `fire_loop.wav`), więc tam
nazwa jest kontraktem. Poniższa konwencja jest dla ludzi i dla spójności repo.

Katalogi:

```text
assets/audio/ambience/weather/                     # pliki współdzielone
assets/world/maps/<mapa>/audio/ambience/weather/   # wariant tylko dla jednej mapy
```

Nazwy:

| Plik | Rola |
|---|---|
| `rain_loop.wav` | bezszwowa pętla deszczu |
| `rain_heavy_loop.wav` | opcjonalny wariant na ulewę (`intensity` blisko 1) |
| `wind_loop.wav` | pętla wiatru — pod śnieg i mgłę |
| `snow_loop.wav` | tylko jeśli ma brzmieć inaczej niż sam wiatr |
| `thunder_1.wav`, `thunder_2.wav`, … | pojedyncze grzmoty do `soundscape.randomEvents` |

Zasady:

- **Sufiks `_loop` = pętla.** Tak silnik już rozróżnia dźwięki
  (`generic.wav` vs `generic_loop.wav`); plik bez sufiksu czytamy jako
  jednorazowy.
- **Warianty numerujemy podkreślnikiem** (`thunder_1`, nie `thunder-1`) —
  w repo dominuje snake_case (`empty_magazine.wav`), a myślniki mają tylko pliki
  zaimportowane bez przemianowania.
- **Tylko małe litery, ASCII, bez spacji i polskich znaków** — ta sama zasada,
  którą [game-objects-creation.md](game-objects/game-objects-creation.md)
  narzuca teksturom.
- **`.wav` dla pętli.** MP3 dokłada ciszę na styku i przy zapętleniu słychać
  „dziurę"; `.mp3` w repo jest używany do muzyki i długich, niezapętlanych
  efektów.
- **Ściągnięte pliki przemianuj.** W `assets/audio/entities/weapons/flamethrower/`
  siedzą nazwy w rodzaju `alex_jauk-flamethrower-sound-effect-421402.mp3`, po
  których nie widać, co to za dźwięk. Pochodzenie zapisuje się w licencji, nie
  w nazwie pliku.
- **Licencja: jeden `LICENSE.txt` na katalog** — czyli
  `assets/audio/ambience/weather/LICENSE.txt`, wzorem
  `assets/audio/entities/weapons/LICENSE.txt`. Wystarczy autor, licencja
  i źródło; warto wypisać, który plik skąd pochodzi, np.:

  ```text
  rain_loop.wav, wind_loop.wav — (c) autor, opengameart.org/content/...
  thunder_1..3.wav — (c) autor, freesound.org/s/...

  Licensed under CC0 1.0 https://creativecommons.org/publicdomain/zero/1.0/
  ```

  Uwaga: tilesety trzymają licencję **per plik** (`city.png.LICENSE.TXT`) —
  dla audio obowiązuje ta katalogowa i jej trzymamy się przy pogodzie.

---

## 5. Implementacja

| Element | Rola |
|---|---|
| `MapMetadata.RenderSettings.Weather` | model konfiguracji (`type`, `intensity`, wiatr, `maxParticles`, `fog`) |
| `WeatherType` | `NONE`, `RAIN`, `SNOW`, `FOG` |
| `WeatherComponent` | stan pogody na encji środowiska — zmiana pól działa natychmiast |
| `WeatherField` | symulacja puli cząstek (spadanie, wiatr, zawijanie) — czysta logika, bez OpenGL |
| `WeatherSystem` | przesuwa symulację i utrzymuje mgłę w zgodzie z komponentem |
| `EnvironmentLayer` | interfejs warstwy środowiskowej rysowanej w buforze sceny |
| `WeatherParticleLayer` | rysuje `WeatherField` (smugi deszczu / płatki śniegu) |
| `FogOverlay` | półprzezroczysty quad po passie światła |
| `AmbientSoundSystem.setWeatherLoop` | prowadzi pętlę dźwiękową pogody (start, zmiana głośności, stop) |

`WeatherSystem` jest zarejestrowany w `Engine`, więc pauza świata (**F1**,
podsumowanie mapy, dialog) zatrzymuje również opady — deszcz nie leci za
zamrożonym panelem. Rysowanie jest świadomie oddzielone od symulacji: warstwy
tylko rysują, a stan przesuwa system, który silnik potrafi zamrozić.

Stan pogody żyje na tej samej **encji środowiska**, co pora dnia. Dzięki temu
przyszły etap (wyzwalacze pogody w strefach mapy, zapis pogody w save) sięgnie
po niego zwykłymi mechanizmami ECS.

---

## 6. Warstwy środowiskowe — wspólna warstwa z animowanymi tłami

`EnvironmentLayer` powstał z myślą o czekającym w backlogu zadaniu **„System
teł animowanych (parallax/edge backgrounds)"**, które również potrzebuje warstwy
rysowanej na całą szerokość widoku. Nowe tła mają dołączyć jako kolejne
implementacje tego interfejsu (`renderSystem.addEnvironmentLayer(...)`), a nie
jako drugi, równoległy mechanizm cząstek.

Kontrakt warstwy:

- rysuje w **przestrzeni ekranu** (piksele od lewego dolnego narożnika),
  bo projekcja 1:1 jest ustawiana przez `RenderSystem` przed wywołaniem,
- nie symuluje — stan przesuwa system, żeby pauza działała,
- `resize` dostaje nowy rozmiar widoku, `dispose` zwalnia własne tekstury.

---

## 7. Weryfikacja podczas developmentu

W repozytorium są trzy mapy pokazowe — wystarczy wskazać jedną w
`assets/data/configs/engine.toml` (`[data.debug] startMap`) i uruchomić grę:

| Mapa | Co pokazuje |
|---|---|
| `weather_rain_night_test` | deszcz z wiatrem + cykl dnia i nocy (doba 120 s) |
| `weather_snow_test` | śnieżyca z wiatrem bocznym, oświetlenie statyczne |
| `weather_fog_test` | gęsta mgła, oświetlenie statyczne |

Mapy nie mają wrogów — służą do oglądania efektu, nie do walki, więc nic nie
przerywa podglądu ekranem śmierci.

Do własnych prób wystarczy dopisać sekcję `weather` do konfiguracji mapy. Log na
poziomie `DEBUG` przy wczytaniu mapy pokazuje, co silnik zrozumiał:

```text
Weather for map <ścieżka>: type=RAIN intensity=0.7 wind=(-60.0,0.0) maxParticles=1500
```

Dobre wartości startowe do oceny wzrokowej:

- **ulewa**: `RAIN`, `intensity 0.9`, `windX -120`,
- **mżawka**: `RAIN`, `intensity 0.2`, `windX -20`,
- **śnieżyca**: `SNOW`, `intensity 0.8`, `windX 60`,
- **gęsta mgła**: `FOG`, `intensity 0.9`, `density 0.6`.

---

## 8. Ograniczenia

- Pogoda jest **statyczna dla mapy** — nie ma przejść między stanami ani
  wyzwalaczy strefowych. Komponent da się zmienić w runtime i zadziała od razu,
  ale nic go dziś nie zmienia.
- Pogoda **nie wpływa na rozgrywkę** — nie skraca zasięgu wykrycia AI, nie
  zmienia celności ani prędkości ruchu.
- **Brak nagrań** — mechanizm dźwiękowy działa, ale w repozytorium nie ma jeszcze
  plików deszczu, wiatru i grzmotów, więc mapy pokazowe są ciche.
- Opady są rysowane w przestrzeni ekranu, więc **nie przewijają się z kamerą**;
  dla deszczu i śniegu jest to zamierzone (padają na obserwatora), ale nie
  nadaje się do efektów przywiązanych do świata.
- Mgła jest **jednolita** — bez gradientu, kłębów ani zależności od pozycji.
