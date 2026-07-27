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

### Stan zasobów i ustawienia map pokazowych

Nagrania leżą w `assets/audio/ambience/weather/` i są podpięte pod trzy mapy
pokazowe:

| Mapa | `intensity` | Pętla | Długość | Głośność pliku | `volume` | Efektywnie | Zdarzenia losowe |
|---|---|---|---|---|---|---|---|
| `weather_rain_night_test` | 0.7 | `rain_loop.wav` | 30 s | −28.5 LUFS | 1.0 | −31.6 LUFS | `thunder_1..4.wav` |
| `weather_snow_test` | 0.8 | `snow_loop.wav` | 15 s | −16.1 LUFS | 0.3 | −28.5 LUFS | — |
| `weather_fog_test` | 0.85 | `wind_loop.wav` | 9.5 s | −16.9 LUFS | 0.25 | −30.3 LUFS | — |

W repozytorium leży też `rain_heavy_loop.wav` (20 s, −18.9 LUFS), na razie nie
używany przez żadną mapę — wariant pod `intensity` blisko 1.

Grzmoty mają **osobne interwały i głośności**, żeby brzmiały jak różne
wyładowania, a nie jak jeden dźwięk w powtórce: `thunder_1` jest krótki i bliski
(`volume 0.7` → −19.0 LUFS), `thunder_3` daleki i cichy (`0.4` → −27.9 LUFS),
`thunder_4` to długie przetaczanie (`0.6`, najrzadziej). Wobec tła deszczu na
−31.6 LUFS daje to grzmoty od 4 do 13 dB nad opadem. Każdy wpis ma własny licznik,
więc łączna częstotliwość to suma — cztery wpisy o interwałach 25–120 s dają
grzmot średnio raz na ~15 s.

Powyższe wartości są **potwierdzone odsłuchem w grze** na wszystkich trzech mapach
i przyjęte bez korekty — pomiar wystarczył, ale przy podmianie któregokolwiek
pliku odsłuch trzeba powtórzyć.

Głośność mierzymy w **LUFS** (`ffmpeg -af ebur128`), nie w RMS ani w szczytach.
Wszystkie pliki są znormalizowane do −1 dBFS, więc szczyt nic nie mówi o tym, jak
głośno brzmią; RMS też myli, bo współczynnik szczytu jest tu skrajnie różny —
`rain_loop.wav` to delikatny deszcz z pojedynczymi kroplami (~30 dB), a wiatr
i śnieg to gęsty szum (~15 dB). Efektywna głośność to
`LUFS_pliku + 20·log10(volume × intensity)`, i tę wartość zestawiamy między
mapami. Po podmianie pliku trzeba **przeliczyć `volume` na nowo**.

Uwaga o `rain_loop.wav`: przy `volume 1.0` jest już na maksimum, bo nagranie
„gentle rain" jest z natury ciche (−28.5 LUFS, o 12 dB ciszej od śniegu). Jeśli
w grze okaże się za ciche, nie ma zapasu w konfiguracji — trzeba podnieść poziom
w samym pliku (kompresja podnosząca tło między kroplami) albo wziąć nagranie
gęstszego deszczu.

### Wymagania techniczne dla plików

Poza nazwą pliki muszą spełniać kilka warunków, bo silnik nie robi za nas nic
z materiałem — puszcza go dokładnie tak, jak leży:

- **Pętla musi być bezszwowa w samym pliku.** `AudioService.playLoop` woła
  `Sound.loop(...)`, czyli skok z ostatniej próbki na pierwszą, bez crossfade'u.
  Plik z fade-inem albo fade-outem daje słyszalną dziurę przy każdym obiegu,
  a różnica poziomów na brzegach — trzask.
- **Bez ciszy na początku one-shotów.** Licznik w `AmbientSoundSystem` mierzy czas
  między *startami odtwarzania*, więc cisza wklejona w plik przesuwa dźwięk
  względem zadanego interwału.
- **Sprawdź brzegi po konwersji z MP3.** Dekoder dokłada wypełnienie ramki —
  w praktyce ~20 ms ciszy na początku pliku (widać to też po długości: 30,024 s
  zamiast równych 30 s). Dla pętli to dziura przy każdym obiegu. To ten sam
  problem, przez który pętle trzymamy w `.wav`; przy materiale pobranym jako MP3
  trzeba go obciąć ręcznie, bo konwersja go nie usuwa.
- **Wyrównane poziomy.** Warianty tego samego zdarzenia (grzmoty) normalizujemy do
  wspólnego szczytu, inaczej przy jednym `volume` część z nich ginie.
- **Krótkie pętle.** `AudioService` ładuje wszystko przez `Gdx.audio.newSound()`,
  czyli **dekoduje cały plik do RAM-u** — nie ma ścieżki strumieniowanej
  (`Music`). Minuta mono 16-bit/44,1 kHz to ~5 MB rezydentnie. Szum (deszcz,
  wiatr, śnieg) nie ma melodii, więc 15–30 s wystarcza; przy dłuższym materiale
  wytnij fragment, zamiast trzymać całość.

Przygotowanie bezszwowej pętli o długości `L` z crossfade'em `X` — ostatnie `X`
sekund przechodzi w początek, dzięki czemu styk jest ciągły:

```bash
# A = materiał docelowy, B = jego naturalna kontynuacja (X sekund dalej)
sox in.wav A.wav trim 0 "$L"
sox in.wav B.wav trim "$L" "$X"
sox A.wav head.wav trim 0 "$X" fade q "$X"   # początek: narastanie
sox B.wav tail.wav fade q 0 "$X" "$X"        # kontynuacja: wygaszanie
sox -m -v 1 head.wav -v 1 tail.wav xfade.wav
sox A.wav body.wav trim "$X"
sox xfade.wav body.wav out.wav
sox out.wav -b 16 final.wav gain -n -1       # normalizacja do -1 dBFS
```

Typ fade'u `q` (kwadrant sinusoidy) daje **stałą moc** przy mieszaniu
nieskorelowanego szumu; `t` (liniowy) zrobiłby w środku crossfade'u dziurę −3 dB.
Weryfikacja bez odsłuchu: zapętl plik dwa razy (`sox f.wav f.wav out.wav`)
i porównaj `Maximum delta` na styku z losowym miejscem — porównywalne wartości
znaczą brak trzasku.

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
| `rain_loop.wav` | bezszwowa pętla deszczu — `weather_rain_night_test` |
| `rain_heavy_loop.wav` | wariant na ulewę (`intensity` blisko 1); w repo, nieużywany przez żadną mapę |
| `wind_loop.wav` | pętla wiatru — `weather_fog_test` |
| `snow_loop.wav` | osobna pętla śniegu — `weather_snow_test` |
| `thunder_1.wav` … `thunder_4.wav` | pojedyncze grzmoty do `soundscape.randomEvents` |

Zasady:

- **Sufiks `_loop` = pętla.** Tę samą konwencję ma ambient terenu zaszyty
  w `AmbientSoundSystem` (`water_loop.wav`, `mud_loop.wav`, `metal_loop.wav`,
  `fire_loop.wav`); plik bez sufiksu czytamy jako jednorazowy.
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
- **Licencja: jeden `LICENSE.txt` na katalog** — gotowy wzór leży w
  [assets/audio/ambience/weather/LICENSE.txt](../assets/audio/ambience/weather/LICENSE.txt),
  na wzór `assets/audio/entities/weapons/LICENSE.txt`. Wypisz **URL do każdego
  pliku osobno**, treść licencji podaj linkiem, a na końcu zanotuj, co zrobiono
  z materiałem — pliki w repo nie są bajt-w-bajt tym, co się pobrało, więc bez
  tej notki nie da się odtworzyć, skąd się wzięły różnice.

  Uwaga: tilesety trzymają licencję **per plik** (`city.png.LICENSE.TXT`) —
  dla audio obowiązuje ta katalogowa i jej trzymamy się przy pogodzie.

  Sam tekst licencji **nie zastępuje informacji o pochodzeniu**: skopiowany
  regulamin serwisu (np. „Content License Summary" z Pixabay) nie mówi, który plik
  skąd pochodzi ani kto jest autorem. Zapisz nazwę pliku, autora i URL do
  konkretnego dźwięku — inaczej po roku nie da się tego odtworzyć. Jeśli źródło ma
  licencję inną niż CC0, sprawdź jej warunki dotyczące redystrybucji: Pixabay
  Content License zakazuje dystrybucji plików „on a Standalone basis", a surowe
  `.wav` w publicznym repozytorium mieszczą się w szarej strefie tego zapisu.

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
