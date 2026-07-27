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

## 4. Implementacja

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

`WeatherSystem` jest zarejestrowany w `Engine`, więc pauza świata (**F1**,
podsumowanie mapy, dialog) zatrzymuje również opady — deszcz nie leci za
zamrożonym panelem. Rysowanie jest świadomie oddzielone od symulacji: warstwy
tylko rysują, a stan przesuwa system, który silnik potrafi zamrozić.

Stan pogody żyje na tej samej **encji środowiska**, co pora dnia. Dzięki temu
przyszły etap (wyzwalacze pogody w strefach mapy, zapis pogody w save) sięgnie
po niego zwykłymi mechanizmami ECS.

---

## 5. Warstwy środowiskowe — wspólna warstwa z animowanymi tłami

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

## 6. Weryfikacja podczas developmentu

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

## 7. Ograniczenia

- Pogoda jest **statyczna dla mapy** — nie ma przejść między stanami ani
  wyzwalaczy strefowych. Komponent da się zmienić w runtime i zadziała od razu,
  ale nic go dziś nie zmienia.
- Pogoda **nie wpływa na rozgrywkę** — nie skraca zasięgu wykrycia AI, nie
  zmienia celności ani prędkości ruchu.
- **Brak dźwięku** — audio pogody to następny etap planu.
- Opady są rysowane w przestrzeni ekranu, więc **nie przewijają się z kamerą**;
  dla deszczu i śniegu jest to zamierzone (padają na obserwatora), ale nie
  nadaje się do efektów przywiązanych do świata.
- Mgła jest **jednolita** — bez gradientu, kłębów ani zależności od pozycji.
