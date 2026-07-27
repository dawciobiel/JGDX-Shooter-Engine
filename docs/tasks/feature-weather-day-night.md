# Plan prac: Cykl dnia i nocy oraz system pogody

Celem zadania jest wprowadzenie dynamicznego oświetlenia zależnego od pory dnia
oraz efektów pogodowych (deszcz, śnieg, mgła), w pełni data-driven,
konfigurowanych per-mapa.

> **Status:** PLANOWANE — plan przed implementacją. Zakres ustalony z
> właścicielem projektu: **etapy 0–3 (wizualia + audio)**. Wpływ na rozgrywkę
> (etap 4) i dynamiczne przejścia pogody (etap 5) są świadomie **poza zakresem**
> tego zadania — patrz sekcja 5.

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

## 2. Etap 1 — cykl dnia i nocy

Model czasu: znormalizowany `[0..1)`, gdzie `0.0` = północ, `0.5` = południe.
Czas płynie w czasie rozgrywki, konfigurowany per-mapa; brak sekcji `dayNight`
= dzisiejsze zachowanie (statyczny ambient).

- [ ] `TimeOfDayComponent` (dane): `time`, `dayLengthSeconds`, `keyframes`,
  `paused`.
- [ ] `TimeOfDaySystem` (zachowanie): inkrementacja czasu z zawijaniem doby,
  interpolacja koloru między klatkami kluczowymi (cyklicznie — ostatnia klatka
  wraca do pierwszej), zapis wyniku do `LightSystem.setAmbientColor`.
- [ ] **Kompozycja multiplikatywna** — kolor z klatki kluczowej **mnoży** bazowy
  `render.ambientColor` mapy, zamiast go zastępować. Dzięki temu klimat biomu
  (np. czerwonawy Mars) utrzymuje się przez całą dobę, a cykl modeluje tylko
  porę dnia.
- [ ] Encja-singleton „environment" tworzona w `PlayState` z
  `mapData.metadata.render` — analogicznie do przekazywania `soundscape`
  do `AmbientSoundSystem`.
- [ ] Zero alokacji: interpolacja w preallokowanym polu `Color`, brak
  `new Vector2`/`new Color` w `update`.
- [ ] Weryfikacja manualna: `dayLengthSeconds` ustawione na ~20 s na mapie
  testowej pozwala przejść pełną dobę bez czekania.

Kształt konfiguracji (`assets/world/maps/<map>/data/config.json`):

```json
"render": {
  "ambientColor": { "r": 1.0, "g": 1.0, "b": 1.0, "a": 1.0, "brightness": 1.0 },
  "lightingEnabled": true,
  "dayNight": {
    "enabled": true,
    "dayLengthSeconds": 600,
    "startTime": 0.35,
    "keyframes": [
      { "time": 0.00, "color": { "r": 0.12, "g": 0.15, "b": 0.35 }, "brightness": 0.30 },
      { "time": 0.25, "color": { "r": 0.85, "g": 0.72, "b": 0.55 }, "brightness": 0.75 },
      { "time": 0.50, "color": { "r": 1.00, "g": 1.00, "b": 1.00 }, "brightness": 1.00 },
      { "time": 0.80, "color": { "r": 0.95, "g": 0.60, "b": 0.35 }, "brightness": 0.65 }
    ]
  }
}
```

## 3. Etap 2 — wizualna pogoda

- [ ] `WeatherComponent` (dane): `type` (`NONE`, `RAIN`, `SNOW`, `FOG`),
  `intensity` `[0..1]`, `windX`/`windY`, `maxParticles`, kolor i gęstość mgły.
- [ ] `WeatherSystem` (zachowanie) — aktualizacja pozycji cząstek w **pooled
  tablicach o stałym rozmiarze** (bez encji ECS na kroplę, bez alokacji, bez
  usuwania: cząstka wychodząca za ekran jest zawijana). Liczba aktywnych
  cząstek = `intensity * maxParticles`.
- [ ] Warstwa rysująca w `engine.graphics`, zaprojektowana pod **wiele warstw
  środowiskowych** (interfejs `EnvironmentLayer` z
  `render(SpriteBatch, camera)`), tak by przyszłe zadanie „System teł
  animowanych (parallax/edge backgrounds)" wpięło się w tę samą warstwę zamiast
  tworzyć drugi mechanizm cząstek.
- [ ] Integracja z `RenderSystem` wzorem `setLightSystem`
  (`renderSystem.setWeatherSystem(...)`), rysowanie **wewnątrz `sceneFbo`**
  przed jego zamknięciem — deszcz i śnieg są wtedy przyciemniane nocnym
  ambientem, co jest fizycznie poprawne.
- [ ] Mgła jako **półprzezroczysty quad po final passie** (nie cząstki, nie
  modyfikacja `lighting.frag`) — jedno wywołanie rysowania, bez zmiany
  kontraktu shadera.
- [ ] Tekstura cząstki generowana proceduralnie z `Pixmap` (wzorem
  `LightSystem.createRadialGradient`) i zwalniana w `dispose()` — **zero nowych
  assetów graficznych**.
- [ ] Cząstki w przestrzeni ekranu: przełączenie macierzy projekcji na ortho
  1:1 wewnątrz FBO i przywrócenie macierzy kamery po rysowaniu.
- [ ] `WeatherSystem` dodany do `Engine` (nie tylko wołany z `RenderSystem`),
  żeby pauza świata zamrażała także deszcz; `resize()` przeliczający obszar
  zawijania cząstek.

## 4. Etap 3 — audio pogody

- [ ] `AmbientSoundSystem.setWeatherLoop(path, volume)` — start/stop/zmiana
  głośności pętli pogodowej, na istniejącej mapie `activeLoops` (bez
  duplikowania logiki pętli).
- [ ] Głośność skalowana `intensity`; `type: NONE` zatrzymuje pętlę.
- [ ] Grzmoty i pojedyncze zdarzenia — przez **istniejące**
  `soundscape.randomEvents` w metadanych mapy, bez nowej maszynerii losowania.
- [ ] Ścieżki dźwiękowe zgodne z konwencją `assets/audio/ambience/`
  i rozwiązywane przez `assetService.resolvePath`.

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

- [ ] `docs/schemas/map.schema.json` — **nowy** schemat dla `config.json` mapy
  (`MapMetadata` 2.0.0): `render` (z `dayNight`, `weather`), `audio`,
  `gameplay`, `completion`.
- [ ] `docs/architektura-map.md` — opis sekcji `render.dayNight`
  i `render.weather` + wzmianka, że `ambientColor`/`lightingEnabled` są od teraz
  realnie honorowane.
- [ ] `docs/system-pogody-i-cyklu-dnia.md` — **nowy** przewodnik: model czasu,
  klatki kluczowe, kompozycja multiplikatywna, typy pogody, koszt wydajnościowy
  i `maxParticles`.
- [ ] `docs/ARCHITECTURE.md` — dopisanie `TimeOfDaySystem` i `WeatherSystem`
  do listy systemów.
- [ ] `docs/tasks.md` — link do tego planu; po zakończeniu przeniesienie
  pozycji do `docs/tasks-completed.md`.
- [ ] Legacy `MapConfig` (v1) zostaje nietknięty — ma własne `ambientColor`
  na starej ścieżce ładowania.

## 7. Testy

- [ ] `TimeOfDaySystemTest` — interpolacja między klatkami kluczowymi,
  zawijanie doby (`0.95 → 0.05` przechodzi przez ostatnią klatkę do pierwszej),
  pusta lista klatek (fallback do bazowego ambientu), `dayLengthSeconds <= 0`
  (brak dzielenia przez zero), clamp `time` do `[0..1)`.
- [ ] `WeatherSystemTest` — mapowanie `intensity` na liczbę aktywnych cząstek
  (w tym `0.0` i `1.0`), zawijanie cząstek poza ekranem, zmiana `type` wywołuje
  wymianę pętli audio (Mockito na `AmbientSoundSystem`/`AudioService`).
- [ ] Testy manualne na Xephyr: pełna doba przy skróconym `dayLengthSeconds`,
  deszcz i śnieg przy różnych `intensity`, mgła, pauza (F1) zamraża opady,
  `resize` nie psuje obszaru cząstek.
- [ ] Do decyzji: czy powstaje dedykowana mapa `weather_test`, czy weryfikujemy
  tymczasową zmianą configu na istniejącej mapie testowej (mapy mają być
  samowystarczalne, więc nowa mapa oznacza własny `map.tmx`).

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
