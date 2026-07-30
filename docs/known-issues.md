# Znane ograniczenia i zaakceptowane brzegi

> Rzeczy, których świadomie **nie** naprawiamy teraz — zaakceptowane brzegi,
> jednoklatkowe przypadki, utajone footguny. To **nie** jest backlog: gdy
> wyzwalacz danego wpisu się ziści, przenieś pozycję do
> [`tasks.md`](tasks.md) jako normalne zadanie do zrobienia.

Czego tu **nie** wpisywać:

- zadań do zrobienia → [`tasks.md`](tasks.md),
- rzeczy już zrobionych → [`tasks-completed.md`](tasks-completed.md),
- footgunów, które już są zaplanowane jako zadanie (np. obronne kopiowanie
  współdzielonych stałych `Color`) — one żyją w `tasks.md`, żeby się nie
  dublować.

Format wpisu:

- **Objaw** — co widać w grze / kiedy się ujawnia.
- **Status** — `zaakceptowane` (świadomie zostawione) lub `obserwowane`.
- **Wyzwalacz rewizji** — konkretny warunek, po którym wracamy do tematu.
- **Kod** — gdzie to siedzi.
- **Commit** — powiązany commit (kontekst).
- **Plan naprawy** — co zrobimy, jeśli wyzwalacz się ziści.

---

## Rozgrywka / walka

### Zaliczenie zabójstwa w klatce śmierci gracza

- **Objaw**: dokładnie w klatce, w której gracz ginie, może się jeszcze
  doliczyć +1/+2 zabójstwa lub przedłużyć seria „UNSTOPPABLE" — od trafień
  pociskami, które gracz wystrzelił tuż przed śmiercią.
- **Status**: zaakceptowane (brzeg jednoklatkowy).
- **Wyzwalacz rewizji**: realnie widoczne resztkowe +1/+2 na HUD w momencie
  zgonu podczas gry.
- **Kod**: bramka `isDead(attacker)` w konsumentach `DeathEvent` —
  `PlayerStatsSystem.onDeath`, blok score/kills w `DamageSystem`,
  licznik serii w `MultiKillSystem`. Bramka w pełni chroni klatki **po**
  śmierci; sama klatka zgonu zależy od kolejności przetwarzania
  `DamageRequest` w jednym przebiegu `DamageSystem` (iteracja po `HashSet`,
  nieuporządkowana).
- **Commit**: `9fd9e3b`.
- **Plan naprawy**: wersja deterministyczna — przetwarzać obrażenia gracza
  jako pierwsze albo odraczać zaliczanie zabójstw do końca przebiegu, po
  ustaleniu, kto w tej klatce faktycznie żyje.

---

## Konfiguracja

### Nieobsługiwane `render.shadowsEnabled` w konfiguracji mapy

- **Objaw**: ustawienie `render.shadowsEnabled: true` w `config.json` mapy
  cicho **nic nie robi** — w silniku nie ma systemu cieni, a pole nie jest
  nigdzie czytane.
- **Status**: zaakceptowane (pole zostawione jako placeholder).
- **Kontekst**: całą sekcję `render` (`ambientColor`, `lightingEnabled`,
  `shadowsEnabled`) zadeklarowano razem w `MapMetadata.RenderSettings`. Dwa
  pierwsze pola były równie martwe do etapu 0 zadania pogody/cyklu dnia —
  wtedy zostały podpięte (`AmbientSettings` → `LightSystem`). `shadowsEnabled`
  został bez implementacji, bo cieni nie ma w żadnym planie.
- **Wyzwalacz rewizji**: (a) ktoś chce realnych cieni → zaimplementować system
  i odczyt tej flagi; albo (b) porządki w schematach → usunąć pole z
  `MapMetadata` i z dokumentacji mapy (bezpieczne — nic go nie czyta).
- **Kod**: `MapMetadata.RenderSettings.shadowsEnabled` (deklaracja), brak
  konsumenta; `AmbientSettings.from` czyta tylko `ambientColor`
  i `lightingEnabled`.
- **Plan naprawy**: usunąć albo zaimplementować — zależnie od tego, który
  wyzwalacz zajdzie.

### Martwe sekcje `scripts` i `ui` w konfiguracji mapy

- **Objaw**: każda mapa ma w `config.json` sekcje `scripts`
  (`{"init": null, "onUpdate": null}`) oraz — część map — `ui`
  (`{"dialogueFontPath": "..."}`). Żadna z nich **nie robi nic**: `MapMetadata`
  ich nie deklaruje, a kod nie czyta. Czcionka dialogów pochodzi wyłącznie
  z globalnego `[screen.ui]` w `assets/data/configs/rendering.toml`.
- **Status**: zaakceptowane (placeholdery pozostawione w plikach map).
- **Kontekst**: wykryte przy pisaniu `docs/schemas/map.schema.json` (etap 1
  zadania pogody/cyklu dnia) — schemat z `additionalProperties: false`
  odrzucał wszystkie 14 map, dopóki obu sekcji w nim nie opisano jako
  nieobsługiwanych. Uwaga: `tasks-completed.md` ma odhaczoną pozycję
  „Implementacja wczytywania czcionki z pliku konfiguracyjnego mapy" — per-mapa
  ta funkcja nie działa, więc albo wpis dotyczył czytania czcionki
  z konfiguracji globalnej, albo jest nieaktualny.
- **Wyzwalacz rewizji**: (a) ktoś chce realnie per-mapowej czcionki dialogów
  lub skryptów mapy → dodać pola do `MapMetadata` i konsumentów; albo
  (b) porządki w konfiguracji map → usunąć obie sekcje z 14 plików i ze
  schematu.
- **Kod**: `MapMetadata` (brak pól `scripts`/`ui`),
  `UISystem` / `DialogueRenderer` / `MenuState` (czytają
  `renderingConfig.getUi().dialogueFontPath`), `docs/schemas/map.schema.json`
  (oba klucze opisane jako nieobsługiwane).
- **Plan naprawy**: usunąć albo zaimplementować — zależnie od tego, który
  wyzwalacz zajdzie.

---

### Nigdy niewypełniane `MapData.mapId`

- **Objaw**: `MapData.mapId` (a także `displayName`) zostaje `null` po
  wczytaniu mapy, mimo że `config.json` mapy ma `mapId`, a `MapMetadata.mapId`
  jest poprawnie zdeserializowane. Kto sięgnie po `mapData.mapId` licząc na
  identyfikator mapy, dostanie `null` — objawia się to dopiero w logach albo
  `NullPointerException`, nie przy kompilacji.
- **Status**: zaakceptowane (pole nieużywane w produkcyjnym kodzie).
- **Kontekst**: żadna ścieżka silnika nie czyta dziś tych pól — zapis gry
  używa własnego `SaveSnapshot.mapId` (ustawianego z identyfikatora bieżącej
  mapy w `SaveService`), a `PlayState` posługuje się ścieżką mapy (`mapPath`).
  Wykryte przy etapie 0 zadania pogody/cyklu dnia: linia logu
  `Lighting for map {}` wypisywała `map null`, dlatego loguje teraz `mapPath`.
  Właściwym źródłem identyfikatora jest `mapData.metadata.mapId`.
- **Wyzwalacz rewizji**: pierwsze realne użycie `MapData.mapId` /
  `MapData.displayName` (np. nazwa mapy na HUD, w podsumowaniu albo w zapisie).
- **Kod**: `MapData.mapId` / `MapData.displayName` (deklaracje bez
  konsumenta), `TiledMapLoader` / `MapServiceV2` (miejsca, w których należałoby
  je przepisać z `MapMetadata`).
- **Plan naprawy**: przy pierwszym użyciu przepisać wartości z
  `MapMetadata` przy budowie `MapData` (jedno miejsce w loaderze) albo usunąć
  oba pola i czytać wprost z `metadata`.

---

## Kod / API

### Szczątkowa wartość enuma `WeaponComponent.AttackType.CONTINUOUS`

- **Objaw**: ustawienie broni na `attackType: "CONTINUOUS"` (dozwolone przez
  `weapon.schema.json`) cicho **nic nie robi** — `CombatSystem.handleShoot` ma
  dla niej pusty `case CONTINUOUS -> {}`.
- **Status**: zaakceptowane (świadomie zachowany placeholder).
- **Kontekst**: `CONTINUOUS` był zaplanowanym typem ataku dla broni z ciągłą
  wiązką („e.g. Beam"), wprowadzonym wraz z wzorcem strategii `AttackType` w
  `7059fb1`. `fireContinuous()` **od początku był pustym stubem** — mechaniki
  nigdy nie zaimplementowano. Pusty stub usunięto w `8df908b6`, zostawiając
  samą wartość enuma (w enumie + `weapon.schema.json`) jako placeholder na
  przyszłą wiązkę. Ciągły ogień, który realnie istnieje, używa zwykłej ścieżki
  ognia plus flagi `isSustained`: miotacz na `PROJECTILE`, działo błyskawic na
  `LIGHTNING`. Uwaga: do 2026-07-30 to zdanie mówiło o miotaczu **nieprawdę** —
  prefab nie miał `isSustained` wcale, więc miotacz odtwarzał dźwięki
  jednorazowe w tempie `fireRate 0.05`. Flaga została dodana; szczegóły w
  [system-dzwieku.md, sekcja 4.8](system-dzwieku.md). Żaden prefab nie
  deklaruje `CONTINUOUS`.
- **Wyzwalacz rewizji**: (a) ktoś chce realnej broni-wiązki → zaimplementować
  `case CONTINUOUS`; albo (b) porządki w enumach/schematach → usunąć wartość
  z `AttackType` i `weapon.schema.json` (bezpieczne — nic jej nie używa).
- **Kod**: `WeaponComponent.AttackType` (definicja enuma),
  `CombatSystem.handleShoot` (pusty `case`), `docs/schemas/weapon.schema.json`
  (lista enuma `attackType`).
- **Commit**: `7059fb1` (wprowadzenie), `8df908b6` (usunięcie stubu),
  `1787825` (dokumentacja w kodzie).
- **Plan naprawy**: usunąć (z enuma, `case`, schematu oraz wzmianki w
  `ARCHITECTURE.md`) albo zaimplementować realny ciągły atak — zależnie od
  tego, który wyzwalacz zajdzie.

---

### Fallback domyślnego dźwięku strzału prawie nie ma odbiorców

- **Objaw**: nic widocznego — kod, który przy audycie **wygląda na martwy, a
  martwy nie jest**. Fallback w `SoundSystem.handleBulletFired` odpala się tylko
  wtedy, gdy `shootSound` broni nie wskazuje istniejącego pliku, a takich
  przypadków pilnuje teraz test.
- **Status**: zaakceptowane (świadomie zachowana siatka bezpieczeństwa).
- **Kontekst**: po dodaniu `AssetReferenceConsistencyTest` każde **nowe**
  odwołanie do nieistniejącego pliku psuje build, więc broń z zepsutą ścieżką
  dźwięku nie wejdzie do repo. Zostają dwie drogi do fallbacku, obie wąskie:
  (a) bronie wpisane świadomie na listę `ACCEPTED_GAPS` w tym teście — dziś
  `WEAPON_c4_kit`, `WEAPON_grenade_launcher`, `WEAPON_landmine_kit`, które
  wskazują nieistniejące pliki i zagrają domyślny strzał, jeśli postawić je na
  mapie; (b) broń bez **żadnego** `shootSound` — teoretycznie, bo test nie ma
  czego sprawdzić, gdy odwołania nie ma. Ta druga jest dziś pusta: jedyne takie
  bronie to biała broń (`knife_wz98`, `machete_karczownik`), a `BulletFiredEvent`
  leci wyłącznie z gałęzi strzelania wymagającej `magazineAmmo > 0` — broń biała
  ma tam domyślne `0` i idzie osobną gałęzią `wantsToMelee`, która tego zdarzenia
  nie publikuje.
- **Wyzwalacz rewizji**: `ACCEPTED_GAPS` przestaje zawierać jakiekolwiek
  `shootSound` (czyli trzy niedokończone bronie dostają swoje nagrania) —
  wtedy fallback traci ostatnich realnych odbiorców.
- **Kod**: `SoundSystem.handleBulletFired` (fallback + sprawdzenie `exists()`),
  `PreloadService` (preload tej samej ścieżki),
  `AssetReferenceConsistencyTest.ACCEPTED_GAPS` (lista, od której zależy
  osiągalność), `CombatSystem` (publikacja `BulletFiredEvent`).
- **Commit**: `78011b8` (naprawa ścieżki fallbacku), `7c744b5` (test spójności).
- **Plan naprawy**: nie usuwać, dopóki treść jest nieskończona — to jedyna
  rzecz, która sprawia, że broń w budowie jest słyszalna na mapie testowej. Gdy
  wyzwalacz zajdzie, rozważyć usunięcie fallbacku razem z jego preloadem,
  **albo** zostawić i dopisać tu, że pełni już tylko rolę zabezpieczenia przed
  brakiem pliku w spakowanej dystrybucji (test sprawdza repo, nie paczkę
  ShadowJar/TAR.GZ).
