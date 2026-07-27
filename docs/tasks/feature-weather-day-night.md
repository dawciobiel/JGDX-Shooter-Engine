# Plan prac: Cykl dnia i nocy oraz system pogody

Celem zadania jest wprowadzenie dynamicznego oświetlenia zależnego od pory dnia
oraz efektów pogodowych (deszcz, śnieg, mgła), w pełni data-driven,
konfigurowanych per-mapa.

> **Status:** etapy **0–3 zrealizowane** (per-mapowe oświetlenie, cykl dnia
> i nocy, wizualna pogoda, audio pogody) — zakres zadania domknięty. Brakuje
> jedynie samych nagrań dźwiękowych (osobne zadanie). Zakres
> ustalony z właścicielem projektu: **etapy 0–3 (wizualia + audio)**. Wpływ na
> rozgrywkę (etap 4) i dynamiczne przejścia pogody (etap 5) są świadomie **poza
> zakresem** tego zadania — patrz sekcja 5.

## 0. Stan wyjściowy (co już jest w silniku)

Cykl dnia i nocy nie wymaga nowego potoku renderowania — cały fundament
istnieje:

- `LightSystem` renderuje światła punktowe (`LightComponent`) do lightmapy FBO
  i przechowuje kolor ambientu (`setAmbientColor`).
- `assets/shaders/lighting.frag` składa scenę jako `diffuse * (ambient + light)`
  — **przyciemnienie świata nocą to animacja `u_ambientColor`**, nic więcej.
- `RenderSystem` renderuje świat do `sceneFbo`, a następnie robi final pass
  shaderem światła (`renderFinalPass`) — punkt zaczepienia dla warstw
  środowiskowych.
- `AmbientSoundSystem` obsługuje pętle tła i losowe zdarzenia dźwiękowe
  (`soundscape.loops`, `soundscape.randomEvents`) — gotowa baza dla deszczu
  i grzmotów.
- `Engine.update` zamraża świat przy `paused`, przepuszczając tylko `UISystem`,
  `RenderSystem` i `DialogueInputSystem` — nowe systemy dodane do `Engine`
  dostaną zamrażanie za darmo.

Wykryte braki w stanie wyjściowym:

- `MapMetadata.RenderSettings` (`ambientColor`, `lightingEnabled`,
  `shadowsEnabled`) występuje w **każdym** `config.json` mapy i jest
  udokumentowany w `docs/architektura-map.md`, ale **nigdy nie jest czytany
  w kodzie** — `PlayState` bierze ambient wyłącznie z globalnego
  `rendering.toml`. Martwa konfiguracja.
- `docs/schemas/` nie zawiera schematu dla `config.json` mapy (jest tylko
  `map_completion.schema.json`), więc rozbudowa sekcji `render` wymaga
  utworzenia tego schematu — inaczej złamiemy obowiązkową zasadę parytetu
  model ⟷ schema ⟷ dokumentacja.
- `LightSystem.getAmbientColor()` alokuje nowy `Color` przy każdym wywołaniu,
  a `RenderSystem.renderFinalPass` woła je **co klatkę** — dziś nieszkodliwe
  (ambient statyczny), przy cyklu dnia to alokacja w pętli renderowania.

## 1. Etap 0 — podpięcie konfiguracji per-mapa — ZREALIZOWANE ✅

- [x] `PlayState.initializeSystems` — ambient bazowy z
  `mapData.metadata.render.ambientColor`, z fallbackiem do
  `context.renderingConfig.getAmbientColor()` gdy metadanych nie ma (zgodność
  wstecz dla map legacy). Rozstrzyganie źródła wydzielone do rekordu
  `AmbientSettings` (`engine.graphics`) — czysta logika, testowalna bez OpenGL.
- [x] Obsługa `render.lightingEnabled` — przy `false` `LightSystem` nie jest
  w ogóle tworzony, a `renderFinalPass` rysuje scenę bez shadera światła
  (podłączenie shadera bez lightmapy przyciemniłoby wszystko do czerni).
- [x] `LightSystem.getAmbientColor()` — zwraca wielokrotnie używane pole
  `Color` zamiast nowej instancji; kontrakt „tylko do czytania" w javadoc.
- [x] **Znalezione przy okazji**: `LightSystem` nigdy nie był zwalniany —
  nie jest rejestrowany w `Engine`, a `RenderSystem.dispose` go pomijał, więc
  jego `FrameBuffer` i tekstura gradientu wyciekały przy każdej zmianie mapy.
  `RenderSystem` przejmuje teraz cykl życia systemu świateł, który renderuje.
- [x] Weryfikacja w działającej grze (`spawning_test` na Xephyr :99):
  ambient `0.35/0.4/0.9` przy `brightness 0.45` faktycznie przyciemnia
  i zabarwia scenę; `lightingEnabled: false` daje pełną jasność (bez czarnego
  ekranu) mimo ciemnego ambientu w configu; wartości neutralne
  (`1.0` + `brightness 1.0`) wyglądają jak przed zmianą.
- [x] Testy: `AmbientSettingsTest` (pierwszeństwo mapy, fallback bez
  metadanych, brak sekcji `render`, brak `ambientColor`, wyłączone światło,
  brak obu źródeł).

Ten etap nie dodał żadnej nowej konfiguracji — tylko uruchomił istniejącą.

## 2. Etap 1 — cykl dnia i nocy — ZREALIZOWANE ✅

Model czasu: znormalizowany `[0..1)`, gdzie `0.0` = północ, `0.5` = południe.
Czas płynie w czasie rozgrywki, konfigurowany per-mapa; brak sekcji `dayNight`
= dzisiejsze zachowanie (statyczny ambient).

- [x] `TimeOfDayComponent` (dane): `time`, `dayLengthSeconds`, `paused`,
  `cycle`.
- [x] `TimeOfDaySystem` (zachowanie): przesuwanie czasu z zawijaniem doby
  i zapis wyniku do `LightSystem.setAmbientColor`. Sama matematyka
  (zegar + gradient) siedzi w `DayNightCycle` — klasie bez zależności od
  OpenGL, żeby dała się przetestować jednostkowo.
- [x] Interpolacja cykliczna — ostatnia klatka kluczowa wraca do pierwszej
  przez północ, więc w cyklu nie ma skoku.
- [x] **Kompozycja multiplikatywna** — kolor z klatki kluczowej **mnoży** bazowy
  `render.ambientColor` mapy, zamiast go zastępować. Dzięki temu klimat biomu
  (np. czerwonawy Mars) utrzymuje się przez całą dobę, a cykl modeluje tylko
  porę dnia.
- [x] Encja środowiska tworzona w `PlayState` z `mapData.metadata.render` —
  analogicznie do przekazywania `soundscape` do `AmbientSoundSystem`. Cykl
  z `enabled: true`, ale bez klatek kluczowych, jest pomijany z ostrzeżeniem
  w logu.
- [x] Zero alokacji na klatkę: próbkowanie zapisuje do tablicy pola, a system
  dostaje encję środowiska przy tworzeniu, zamiast odpytywać o komponenty
  (zapytanie alokuje listę).
- [x] `TimeOfDaySystem` zarejestrowany w `Engine`, więc pauza świata (**F1**,
  podsumowanie mapy, dialog) zatrzymuje też zegar doby.
- [x] Testy: `DayNightCycleTest` (interpolacja, przejście przez północ,
  kolejność klatek w pliku, jedna klatka, pusta lista, duplikat `time`,
  zawijanie i tempo zegara, budowa z konfiguracji mapy).
- [x] Weryfikacja manualna przy skróconym `dayLengthSeconds` — pełna doba
  w kilkanaście sekund.
- [x] Dokumentacja: [system-cyklu-dnia-i-nocy.md](../system-cyklu-dnia-i-nocy.md)
  oraz sekcja `render` w [architektura-map.md](../architektura-map.md).

Kształt konfiguracji (`assets/world/maps/<map>/data/config.json`) — klatki mają
płaskie pola `r`/`g`/`b`, bez zagnieżdżonego obiektu `color`, żeby nie mieszać
dwóch źródeł `brightness`:

```json
"render": {
  "ambientColor": { "r": 1.0, "g": 1.0, "b": 1.0, "a": 1.0, "brightness": 1.0 },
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

## 3. Etap 2 — wizualna pogoda — ZREALIZOWANE ✅

- [x] `WeatherComponent` (dane): `type` (`NONE`, `RAIN`, `SNOW`, `FOG`),
  `intensity` `[0..1]`, `windX`/`windY`, kolor i gęstość mgły. `maxParticles`
  jest w konfiguracji mapy (rozmiar puli alokowanej raz), nie w komponencie.
- [x] `WeatherSystem` (zachowanie) — przesuwa symulację i utrzymuje mgłę
  w zgodzie z komponentem. Sama symulacja siedzi w `WeatherField`: **pula
  o stałym rozmiarze** w tablicach `float`, bez encji ECS na kroplę, bez
  alokacji, bez usuwania (cząstka za ekranem jest przestawiana). Liczba
  aktywnych cząstek = `intensity × maxParticles`. `WeatherField` nie zna
  OpenGL, więc jest testowalny jednostkowo.
- [x] Warstwa rysująca w `engine.graphics`: interfejs `EnvironmentLayer`
  (`render(SpriteBatch)` w przestrzeni ekranu, `resize`, `dispose`) plus
  implementacja `WeatherParticleLayer`. `RenderSystem.addEnvironmentLayer(...)`
  przyjmuje dowolną liczbę warstw, więc „System teł animowanych" dołączy jako
  kolejna implementacja, a nie drugi mechanizm cząstek.
- [x] Rysowanie **wewnątrz `sceneFbo`** przed jego zamknięciem — deszcz
  i śnieg są przyciemniane nocnym ambientem. Warstwy nie są własnością
  `RenderSystem` (inaczej niż `LightSystem`): ich cyklem życia zarządza
  `WeatherSystem`, który jako system silnika i tak dostaje `resize`/`dispose`.
- [x] Mgła jako **półprzezroczysty quad po final passie** (`FogOverlay`) —
  jedno wywołanie rysowania, `lighting.frag` nietknięty. W buforze sceny noc by
  ją wygasiła, a realne zamglenie w nocy nadal rozprasza światło.
- [x] Tekstury generowane proceduralnie z `Pixmap` (smuga deszczu z wygaszanymi
  końcami, miękki płatek śniegu, piksel dla mgły) i zwalniane w `dispose()` —
  **zero nowych assetów graficznych**.
- [x] Cząstki w przestrzeni ekranu: projekcja przełączana na ortho 1:1
  wewnątrz FBO. Przywracanie macierzy kamery jest zbędne — każdy pass następnej
  klatki i tak ustawia własną projekcję.
- [x] `WeatherSystem` dodany do `Engine`, więc pauza świata zamraża także
  opady; `resize()` przelicza obszar zawijania cząstek.
- [x] Testy: `WeatherFieldTest` (mapowanie intensywności na pulę, clamp
  i wartości niepoprawne, typy nie-opadowe, `null`, zawijanie przy spadaniu
  i przy silnym wiatrze, pusta i ujemna pula, `resize`).
- [x] Schemat: sekcja `render.weather` w `docs/schemas/map.schema.json`
  (z enumem typów), zwalidowana przeciw 14 mapom i przeciw przykładowej
  konfiguracji pogody.
- [x] Dokumentacja: [system-pogody.md](../system-pogody.md) + sekcja `render`
  w [architektura-map.md](../architektura-map.md) i potok w `ARCHITECTURE.md`.

## 4. Etap 3 — audio pogody — ZREALIZOWANE ✅

- [x] `AmbientSoundSystem.setWeatherLoop(path, volume)` — start, zmiana głośności
  i stop pętli pogodowej. Pętla jest prowadzona **osobno** od `activeLoops`, żeby
  wyzwalacz `AMBIENT_STOP` w strefie mapy jej nie wyciszył; ponowne zgłoszenie tej
  samej ścieżki tylko reguluje głośność, bo restart dawałby słyszalny klik.
  Dołożone `AudioService.setInstanceVolume(...)` (libGDX `Sound.setVolume`), żeby
  zmiana intensywności nie wymagała restartu dźwięku.
- [x] Głośność skalowana `intensity` (`volume × intensity`); `type: NONE`,
  `intensity 0` albo brak ścieżki zatrzymuje pętlę. Zgłoszenie do systemu dźwięku
  idzie tylko przy realnej zmianie, nie co klatkę.
- [x] Grzmoty i pojedyncze zdarzenia — przez **istniejące**
  `soundscape.randomEvents` w metadanych mapy, bez nowej maszynerii losowania
  (udokumentowane w przewodniku).
- [x] Ścieżki rozwiązywane przez `assetService.resolvePath` (wprost albo względem
  katalogu `assets/`); nierozwiązana ścieżka daje ostrzeżenie w logu i ciszę,
  zamiast wywalać mapę.
- [x] Konfiguracja: `render.weather.audio` (`loop`, `volume`) w modelu, schemacie
  i dokumentacji.
- [x] Testy: `AmbientSoundSystemWeatherTest` (start, brak restartu przy tej samej
  ścieżce, regulacja głośności, przełączenie pogody, `null`/zero głośności,
  podwójny stop, nierozwiązany asset, nieudane odtworzenie, `dispose`) oraz
  `WeatherSystemVolumeTest` (skalowanie i clamp).
- [x] Weryfikacja w grze: pętla startuje z głośnością `0.42` przy
  `volume 0.6 × intensity 0.7`, ścieżka rozwiązana, zero błędów w logu.
- [ ] **Brakujące nagrania** — w repozytorium nie ma plików deszczu, wiatru ani
  grzmotów (`assets/audio/ambience/` to tylko `generic*.wav`), więc mapy pokazowe
  są celowo ciche. Osobne zadanie w `tasks.md`.

## 5. Poza zakresem (świadomie odłożone)

Te punkty **nie wchodzą** do tego zadania, ale wpływają na projekt, więc
zostają zapisane, by nie zablokować ich później:

- **Etap 4 — wpływ na rozgrywkę.** Percepcja AI to dziś jeden skalar
  `ai.detectRange`, czytany w `AISystem`, `CanSeePlayer` i debugu
  `RenderSystem`. Gdy przyjdzie kolej na „mgła skraca zasięg wykrycia":
  **nie modyfikować `ai.detectRange` w miejscu** (to wartość z prefabu —
  degraduje się nieodwracalnie przy każdej zmianie pogody), a wprowadzić
  osobny mnożnik czytany w punkcie detekcji
  (`detectRange * perceptionMultiplier`). Ten sam mechanizm potrzebny jest
  power-upowi `PICKUP_invisibility` z backlogu — warto zaprojektować raz,
  dla obu.
- **Etap 5 — dynamika i trwałość.** Przejścia między stanami pogody,
  wyzwalacze strefowe (`TriggerEvent` → zmiana pogody), losowy scheduler oraz
  zapis pory dnia i pogody w save (`SaveSnapshot` ma dziś tylko `playTime`;
  encja-singleton „environment" zapisze się przez istniejący `EntitySnapshot`).
- **Ciągłość pory dnia między mapami** — obecny model jest per-mapa; wariant
  „czas doby jako stan sesji" (jak `sessionScore` w `GameStateManager`)
  pozostaje otwarty.

## 6. Konfiguracja, schematy i dokumentacja

Obowiązkowy parytet model ⟷ schema ⟷ dokumentacja:

- [x] `docs/schemas/map.schema.json` — **nowy** schemat dla `config.json` mapy
  (`MapMetadata` 2.0.0): `render` (z `dayNight`), `audio`, `gameplay`,
  `completion`, a także opisane jako nieobsługiwane `scripts` i `ui`.
  Zwalidowany przeciw wszystkim 14 mapom. `weather` dojdzie w etapie 2.
- [x] `docs/architektura-map.md` — opis sekcji `render` (`ambientColor`,
  `lightingEnabled`, `dayNight`) + wskazanie schematu. `render.weather` dojdzie
  w etapie 2.
- [x] `docs/system-cyklu-dnia-i-nocy.md` — **nowy** przewodnik: model czasu,
  konfiguracja, kompozycja multiplikatywna, interpolacja przez północ,
  implementacja, weryfikacja i ograniczenia. Pogoda dojdzie osobnym dokumentem
  albo sekcją w etapie 2.
- [x] `docs/ARCHITECTURE.md` — `TimeOfDaySystem` w kolejności systemów, opis
  sekcji `render` mapy i zachowania passu światła przy `lightingEnabled: false`.
  `WeatherSystem` dojdzie w etapie 2.
- [ ] `docs/tasks.md` — link do tego planu; po zakończeniu przeniesienie
  pozycji do `docs/tasks-completed.md`.
- [ ] Legacy `MapConfig` (v1) zostaje nietknięty — ma własne `ambientColor`
  na starej ścieżce ładowania.

## 7. Testy

- [x] `DayNightCycleTest` — interpolacja między klatkami kluczowymi, przejście
  przez północ, kolejność klatek w pliku bez znaczenia, jedna klatka (stały
  ambient), pusta lista i `null` (neutralne mnożniki), duplikat `time` (brak
  dzielenia przez zero), `wrap`/`advance` (tempo, zawijanie, `dayLength <= 0`),
  budowa z konfiguracji mapy. Nazwa inna niż w planie, bo logika czasu
  i gradientu żyje w `DayNightCycle`, nie w systemie.
- [ ] `WeatherSystemTest` — mapowanie `intensity` na liczbę aktywnych cząstek
  (w tym `0.0` i `1.0`), zawijanie cząstek poza ekranem, zmiana `type` wywołuje
  wymianę pętli audio (Mockito na `AmbientSoundSystem`/`AudioService`).
- [ ] Testy manualne na Xephyr: pełna doba przy skróconym `dayLengthSeconds`,
  deszcz i śnieg przy różnych `intensity`, mgła, pauza (F1) zamraża opady,
  `resize` nie psuje obszaru cząstek.
- [x] Rozstrzygnięte: powstały **trzy mapy pokazowe** —
  `weather_rain_night_test` (deszcz + cykl dnia i nocy), `weather_snow_test`
  i `weather_fog_test`. Skopiowano z `sniper_test` wyłącznie `map.tmx`
  i `config.json` (tileset jest referencją do współdzielonej tekstury, więc nie
  ma duplikacji binariów), usunięto wrogów, a `[data.debug] startMap` wskazuje
  mapę z deszczem.

## 8. Ryzyka

- **Wydajność opadów** — jedyne bezpieczne rozwiązanie to pooled tablice
  i jeden batch; wariant „encja ECS na kroplę" (wzorem
  `ParticleComponent`/`ParticleUpdateSystem`) rozpadłby się przy tysiącach
  cząstek: churn encji i alokacje w pętli klatki.
- **Kolejność z passem światła** — cząstki wewnątrz `sceneFbo`, mgła po final
  passie. Pomyłka w kolejności daje deszcz świecący w nocy albo mgłę
  przyciemnianą dwa razy.
- **Dwa równoległe systemy cząstek** — ryzyko zmaterializuje się, jeśli „System
  teł animowanych" powstanie niezależnie; stąd projektowanie warstwy
  `EnvironmentLayer` już teraz.
- **Widoczna zmiana wyglądu istniejących map** — etap 0 uruchamia
  konfigurację, która dziś jest ignorowana. Przegląd wszystkich 14 map
  wykonany: żadna nie ma przyciemnionego ambientu (`brightness` wszędzie `1.0`
  — **ustawione celowo, żeby mapy były jasne i wygodne w testowaniu**; docelowe
  dostrojenie oprawy to osobne zadanie w [`tasks.md`](../tasks.md)),
  ale 6 map ma barwne tinty, które od teraz zaczną działać:
  `map_rotation_to_Mars` (`1.0/0.7/0.5` — czerwonawy),
  `map_rotation_to_Wenus` (`1.0/0.85/0.7` — ciepły) oraz `dodger_test`,
  `gossip_test_los`, `gossip_test_telepath`, `spawner_alert_test`
  (`0.8/0.8/1.0` — chłodny błękit). To zamierzony efekt, nie regresja, ale
  wymaga potwierdzenia wizualnego przy odbiorze etapu 0.
