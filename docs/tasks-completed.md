# Lista Zadań Zrealizowanych — Silnik Gry Shooter (Architektura ECS)

<!-- Format tego pliku: jedno zadanie = jedna linia, celowo długa (opis + kontekst).
     Zawijanie rozbiłoby czytelność listy, dlatego limit długości linii jest tu wyłączony. -->
<!-- markdownlint-disable-file MD013 -->

## Etap 18: Jakość kodu i wydajność silnika (ZAKOŃCZONE)

- [x] **Logowanie błędu ładowania Behavior Tree przez SLF4J** — `BehaviorTreeSystem.initializeTree` używał `System.err.println` w bloku catch; zamieniono na `EngineLoggers.ENGINE.error(...)` z przekazaniem wyjątku (stack trace), spójnie z resztą silnika.
- [x] **Konsolidacja `ARCHITECTURE.md` / `AI_CONTEXT.md`** — `ARCHITECTURE.md` uczyniono dokumentem kanonicznym; `AI_CONTEXT.md` przerobiono na krótki primer (po angielsku) wskazujący na `ARCHITECTURE.md` (architektura), `docs/metadata/` (auto-generowany inwentarz kodu), `tasks.md` (zadania) i `CLAUDE.md` (workflow). Usunięto zduplikowane/nieaktualne treści (wersja LibGDX, uproszczona kolejność systemów, lista zadań Etap 12).
- [x] **Zabójstwa/serie nie zaliczane martwemu graczowi** — po śmierci gracza jego pociski wciąż w locie trafiały wrogów, a te zgony były doliczane martwemu graczowi (rosnący licznik zabójstw na HUD i przedłużana seria „UNSTOPPABLE"), przez co wyglądało to jak zaliczanie własnej śmierci gracza. Dodano bramkę `isDead(attacker)` (sprawdza `HealthComponent.isDead`) w konsumentach `DeathEvent`: `PlayerStatsSystem.onDeath`, blok score/kills w `DamageSystem` i licznik serii w `MultiKillSystem`. Klatki po śmierci są w pełni chronione; dokładna klatka zgonu pozostaje zależna od kolejności w pojedynczym przebiegu `DamageSystem` (akceptowalny brzeg jednoklatkowy). Commity `9fd9e3b` (fix) + `7aac886` (regeneracja metadanych pod hud-layout schema).
- [x] **Obronne kopiowanie współdzielonych stałych `Color`** — usunięto utajony footgun tego samego typu, który spowodował znikanie żółtych numerów obrażeń (mutacja `Color.YELLOW` przez iskrę muzzle flash, `528ae2c`). Owinięto w `new Color(...)`: fallbacki `primaryColor`/`accentColor` w `ProceduralCharacterRenderer` (`Color.WHITE`/`Color.RED`), pola `textColor`/`choiceColor`/`highlightColor` w `DialogueUIStyle`, oraz — znalezione przy przeglądzie poza backlogiem — fallback deserializera Jackson `GdxModule.ColorDeserializer` (`return Color.WHITE`), który wpuszczał współdzieloną stałą do pól modeli konfiguracji. Przejrzano cały kod: pozostałe odwołania do stałych `Color` są bezpieczne (`setColor`/`newDrawable`/`style.fontColor` są transient lub kopiowane przez framework; `LightComponent` i `EntityFactory` kopiują `new Color(...)` przy tworzeniu komponentów). Żadne pole ani komponent nie aliasuje już współdzielonej stałej.
- [x] **Konsolidacja pakietu eventów** — przeniesiono `HitEvent` i `HitNotificationEvent` z osieroconego pakietu `pl.shooter.events` do `pl.shooter.engine.events`, gdzie żyją wszystkie pozostałe eventy, usuwając niespójność pakietową. Zaktualizowano deklaracje pakietów, 8 importów (5 w silniku + 3 w testach), usunięto zbędny import `Event` (ta sama paczka) oraz pusty katalog `pl/shooter/events`. Metadane zregenerowane project-inspectorem (`package-index.yaml` 32→31 pakietów, `event-index.yaml`, `project-metadata.json`). Kompilacja i testy dotknięte refaktorem przechodzą.
- [x] **`EntityManager.getEntityById(int)` w O(1)** — liniowy skan po zbiorze encji zamieniony na lookup w mapie `id → Entity`, utrzymywanej w zgodzie ze zbiorem encji we wszystkich punktach cyklu życia (`createEntity`, `restoreEntity`, `removeEntity`, `clear`). Metoda jest na gorących ścieżkach — 8 miejsc wywołań (spawning, attachment, kolizje, `DamageSystem`, `PlayerStatsSystem`, `MultiKillSystem`). Dodano `EntityManagerTest` pokrywający lookup oraz spójność mapy przy create/remove/restore/clear/nieznanym id. Pełny zestaw testów zielony.
- [x] **Martwy/pusty kod** — usunięto puste metody `EntityFactory.createShellEjection` (zero wywołań), `createHealthPickup` i `createAmmoBox` (wołane, ale to no-opy) wraz z martwą ścieżką dropu lootu w `DamageSystem` (blok `roll` z nieosiągalną gałęzią `else if (roll < 0.10)` — health nigdy nie spadał) oraz osieroconymi importami `MathUtils`/`WeaponComponent`. Usunięto też nieużywaną prywatną `ConfigService.loadExternalConfig`. Zmiana bez wpływu na runtime (metody były puste). Intencja „wrogowie dropią loot po śmierci" zapisana jako feature w `tasks.md` (Etap 12) — strona zbierania (`ItemPickupSystem` + prefaby `PICKUP_*`) już istnieje, brakuje tylko data-driven dropu. Pełny zestaw testów zielony.
- [x] **Alokacje w gorących ścieżkach walki** — wyeliminowano alokacje per-strzał w `CombatSystem`: `getMuzzleWorldPos` zwracał `new Vector2` na każdy strzał (pociski/raycast/lightning), `fireRaycast`/`fireLightning` tworzyły `new Vector2` na punkt trafienia, a `fireLightning` `new HashSet` na strzał. Zamienione na współdzielone scratch-pola (`muzzleScratch`, `hitPointScratch`, `lightningHitScratch` czyszczony przez `clear()`). Bezpieczne, bo `handleShoot` dysponuje jednym, niereentrantnym strzałem na `ShootEvent` (jednowątkowe `update()`). Dodano `CombatSystemTest.testLightningScratchIsResetBetweenShots` — strzela dwukrotnie i weryfikuje reset scratcha; potwierdzone negatywnie (bez `clear()` test pada). Pełny zestaw testów zielony. Uwaga: `getEntitiesWithComponents` w `performRaycast`/`findNearestValidTarget` nadal alokuje listę — to osobne zadanie „wydajność zapytań ECS".
- [x] **CI: guard na drift metadanych** — nowy job `metadata` w `.github/workflows/tests.yml`: regeneruje metadane przez `./gradlew -p tools/project-inspector run` i failuje, gdy `docs/metadata` różni się od kodu (`git status --porcelain docs/metadata/` niepuste → błąd z instrukcją, jak zregenerować i zacommitować). Chroni przed rozjechaniem się metadanych z kodem, które trafiło nas ręcznie kilkukrotnie. Logika przetestowana lokalnie w obie strony (czysto → pass, sztuczny dryf → fail); `main` jest obecnie zgodny. Uzupełnione osobnym zadaniem „CI: testy `project-inspector`" (poniżej).
- [x] **CI: testy `project-inspector`** — standalone build narzędzia `project-inspector` (5 klas testowych: analyzer/scanner/util, JUnit 5) był dotąd pomijany w CI. Dodano dedykowany job `inspector` w `.github/workflows/tests.yml` uruchamiający `./gradlew -p tools/project-inspector test --no-daemon`, z raportem wyników przez `dorny/test-reporter` (jak główny job `test`). Testy przechodzą lokalnie; job równoległy do `test`/`metadata`.
- [x] **Wydajność zapytań ECS** — `getEntitiesWithComponents` skanował **wszystkie** encje i alokował nową listę na każde z ~kilkudziesięciu wywołań na klatkę (~O(n²) + presja GC; używane w ~30 systemach, per-klatka). Dodano do `EntityManager` odwrotny indeks `komponent → zbiór encji`, utrzymywany w `addComponent`/`removeComponent`/`removeEntity`/`clear`. Zapytanie steruje teraz **najrzadszym** wymaganym komponentem (`O(n_najrzadszy)` zamiast `O(n_wszystkie)`) i iteruje tylko jego encje, sprawdzając obecność w pozostałych zbiorach. **API bez zmian** — sygnatura i typ zwracany te same, ~75 miejsc wywołań i systemy nietknięte. Zapytania selektywne (gracz/spawner/`DamageRequest`/pociski/AI) drastycznie tańsze; szerokie (np. `Transform`) są z natury `O(wynik)`. Dodano test różnicowy w `EntityManagerTest` (3000 losowych mutacji × zapytania, porównanie z brute-force przez `hasComponent`; zweryfikowany negatywnie — bez utrzymania indeksu pada) + testy celowane. Pełny zestaw zielony. Faza 2 (warianty bez alokacji dla hot-callerów) świadomie odłożona jako osobne, wstecznie kompatybilne rozszerzenie.

## Etap 17: Dokumentacja

- [x] **Aktualizacja dokumentacji broni wybuchowych** — Dodano opis zachowania BOUNCING, systemu detonacji, DetonationSystem i nowych typów broni wybuchowych.
- [x] **Implementacja nowych broni wybuchowych** — Zrealizowano ładunek C4 (zdalnie odpalany), wyrzutnię granatów (granaty odbijające się, wybuch czasowy 2-3s) i minę przeciwpiechotną.
- [x] **Uzupełnienie `docs/ARCHITECTURE.md`** — Wypełniono wszystkie placeholdery `[...]` na podstawie kodu: uzasadnienie własnego ECS, ładowanie i kompozycja prefabów (`templates`/`parent`), dual Blackboard + Gossip, dispatch broni (enum switch na `ShootEvent`), wybór renderera (global → komponent → debug), tabela serwisów, schemat map `config.json` (`MapMetadata`), przepływ danych i realna kolejność systemów z `PlayState`.

## Etap 16: Refactoring

- [x] **Deduplikacja `JsonService`** — Usunięto nieużywaną klasę `pl.shooter.engine.util.JsonService` (jej `ObjectMapper` nigdy nie był wołany; jedyne odwołanie to kotwica classpath w `I18nService`, przełączona na `I18nService.class`). Pozostał jeden serwis: `pl.shooter.engine.config.JsonService`.
- [x] **Ujednolicenie pakietów util/utils** — Po usunięciu `JsonService` pakiet `pl.shooter.engine.util` stał się pusty i został usunięty; pozostał tylko `pl.shooter.engine.utils` (`CursorUtils`).
- [x] **Rail_gun wskaźnik obrażeń** Broń wyświetla wskaźnik zadawanych obrażeń tylko w przypadku śmiertelnego trafienia. Zadawane obrażenia powinny być wyświetlane zawsze.
  id:: 6a453763-6b53-45df-b41a-6e916fd3bd54
- [x] **Weryfikacja potrzeby istnienia klasy** `LegacyMapLoader.java` — czy to martwy kod? Jeśli tak, warto usunąć przed commitem.
  collapsed:: true
  - **Wynik**: Był to martwy kod. Wszystkie mapy używają formatu Tiled (.tmx), nie ma map w formacie V1 (map.json)
  - **Usunięte**: `LegacyMapLoader.java` i `MapServiceV1.java` (tylko używane przez LegacyMapLoader)
  - **Zaktualizowano**: `MapService.java` - usunięto referencje do v1Loader, teraz używa tylko TiledMapLoader
- [x] **Weryfikacja potrzeby istnienia dokumentu** `docs/database-schema.md` — Dokument nie jest aktualny. Był stworzony w dawnej fazie rozwojowej projektu (konfiguracja z SQLite zamiast JSON.
  collapsed:: true
  - **Wynik**: Dokument był nieaktualny - opisywał porzucony pomysł konfiguracji w SQLite zamiast JSON
  - **Usunięte**: `docs/database-schema.md` - nie był używany w kodzie, tylko wspomniany w tasks.md i plikach logseq
- [x] **Optymalizacja ładowania i zwalniania zasobów** Sprawdzić czy zasoby wyczytane dla "starej" mapy są zwalniane przed wczytaniem kolejnej podczas gry.
  collapsed:: true
  - **Wynik**: Zasoby są prawidłowo zwalniane. Przy zmianie mapy:
    - `GameStateManager.setAbsoluteState()` wywołuje `dispose()` na wszystkich stanach w stosie
    - `PlayState.dispose()` wywołuje `context.assetService.dispose()` i `context.audioService.dispose()`
    - Nowy `LoadingState` tworzy świeże instancje `AssetService` i `AudioService`
  - **Brak wycieków pamięci**: Obecna implementacja poprawnie zarządza zasobami przy zmianie map

## Etap 15: Quality Assurance i System Testowy (ZAKOŃCZONE)

- [x] **Testy jednostkowe (JUnit 5 / Mockito)**
  collapsed:: true
  - **Logika fizyki i kolizji**:
   collapsed:: true
    - [x] Boundary checks i walkability dla ruchu opartego na kafelkach/siatce.
    - [x] Detekcja kolizji: jednostki vs teren, jednostek vs jednostek.
    - [x] Poprawność i optymalność algorytmu A* (przypadki brzegowe).
    - [x] Logika Z-ordering i warstwowości renderowania.
  - **Logika gry**:
   collapsed:: true
    - [x] Cykl życia jednostek: spawning/despawning (spójność stanu).
    - [x] Obliczenia obrażeń i zdrowia (mnożniki, pancerz).
    - [x] Walidacja akcji: koszty zasobów, cooldowny, efekty trafień.
    - [x] Maszyna stanów: poprawne przejścia (np. IDLE → MOVE → SHOOT).
  - **Renderowanie (Mocki)**:
   collapsed:: true
    - [x] Obliczenia współrzędnych tekstur dla kafelków.
    - [x] Logika przycinania (culling) dla viewportu i granic kamery.
- [x] **Testy integracyjne (Scenariusze kompleksowe)**
  collapsed:: true
  - [x] Sekwencja bojowa: od spawnu, przez ruch i atak, aż po śmierć jednostki.
  - [x] Interakcje wielu jednostek: unikanie przeszkód, rozwiązywanie nakładających się kolizji.
  - [x] Spójność pętli gry: Physics tick → Collision → Rendering update.
- [x] **Testy regresyjne i stabilności**
  collapsed:: true
  - [x] Implementacja Snapshot testing (AssertJ lub autorskie rozwiązanie) dla stanów świata.
- [x] **Dokumentacja techniczna systemu testowego** (docs/testing-guide.md)

## Etap 14: System Broni i Amunicji 2.0 (ZAKOŃCZONE)

- [x] **Refaktoryzacja "Direct State"** (Usunięcie encji amunicji na rzecz liczników w WeaponComponent)
- [x] **Synchronizacja HUD** (Bezpośredni odczyt stanu broni i inwentarza, poprawa czytelności tła)
- [x] **Dynamiczny Muzzle Flash** (Efekt wylotowy przywiązany do postaci, obsługujący rotację i offsety)
- [x] **Debouncing Dźwięków** (Blokada spamu reload i empty_magazine, konfigurowalne opóźnienie w engine.toml)
- [x] **Usprawnienia Railguna** (Wizualizacja promienia, zasięg, dynamiczny kolor wiązki)
- [x] **Optymalizacja Inwentarza** (Uproszczona mapa ammoCounts, usunięcie AmmoComponent)
- [x] **Aktualizacja Schematów JSON i Dokumentacji** (Pełna zgodność docs/ z kodem)
- [x] **Nowy stan jednostek: TAUNT** (Dodanie animacji i dźwięków "poniżania" przeciwnika po zabójstwie lub przy celebracji)

## Etap 13: Standaryzacja Wizualna i Balans (ZAKOŃCZONE)

- [x] **Upgrade do rozdzielczości 1080p** (Dynamiczne skalowanie HUD i czcionek)
- [x] **Model Hybrydowy Renderera** (Pełna zgodność wszystkich 11 prefabów z trybem PROCEDURAL i SPRITE)
- [x] **Refaktoryzacja Stanów Animacji** (Ujednolicenie MOVE, MELEE, SHOOT, DIE w kodzie i konfigach)
- [x] **System Balansu Obrażeń** (Komponent Attack z mnożnikiem `damageMultiplier`) — *mechanizm usunięty 2026-08-01.* Był czytany w dwóch miejscach (`CombatSystem` przy ciosie, `EntityFactory` przy powoływaniu pocisku), przestał w `8df908b` jako skutek uboczny refaktoryzacji broni i amunicji, i przez dwa miesiące był deklarowany w danych bez działania. Wpis zostaje, bo opisuje, co wtedy zrobiono.
- [x] **Usprawnienia AI dużych jednostek** (Dynamiczna separacja kolizji, auto-przeładowanie broni)
- [x] **Wizualny wskaźnik orientacji (Debug Forward Line)**
- [x] **Nowe narzędzie: AtlasBuilder** (Automatyczne pakowanie tekstur przy użyciu libGDX TexturePacker)

## Etap 12: Mechaniki Zaawansowane i Content (W TRAKCIE)

- [x] **Per-instancyjne override'y komponentów w TMX (`comp.*`)** — pojedynczą jednostkę postawioną na mapie można odchylić od jej prefabu, bez dotykania pozostałych egzemplarzy tego typu. Właściwości obiektu Tiled w formacie `comp.<Komponent>.<pole>[.<pole zagnieżdżone>]` (np. `comp.LootDrop.prefab`, `comp.Health.hp`) są parsowane przez nowy `ComponentOverrideParser` (płaskie właściwości Tiled → mapa zagnieżdżona) do `EntityEntry.componentOverrides`, a stamtąd przez `EntityFactory.instantiate(..., overrides)` / `ConfigService.get(path, overrides)` trafiają do `PrefabEntityBuilder`. Scalanie robi `PrefabService.withOverrides` — te same reguły co przy kompozycji szablonów (deep merge map, nadpisanie list i wartości prostych), na **kopii** (prefaby są cache'owane i współdzielone, więc merge ich nie mutuje). Łańcuch precedencji: `parent → templates → prefab → override z TMX`. Override'y wchodzą **przed** budową komponentów, więc widzi je też `postProcess` (m.in. tworzenie renderera). Można dodać komponent, którego prefab nie ma (`LootDrop` na jednym wrogu), a `comp.<Komponent>` bez pola dodaje komponent z wartościami domyślnymi; usuwanie komponentu nie jest wspierane. `SPAWNER` ich nie obsługuje (buduje jednostki w runtime z własnej puli) — ostrzeżenie w logu. Save/load bez zmian, bo `SaveService` serializuje instancje komponentów, nie prefab. To realizacja odkładanego „wspólnego zadania «właściwości TMX → komponenty»" (por. `ScoreValue`). Interfejs `EntityBuilder` dostał domyślną metodę `build(node, assets, overrides)`, więc pozostałe buildery są nietknięte. Nowe testy: `ComponentOverrideParserTest` (parsowanie, w tym klucze zniekształcone i konflikty ścieżek), `PrefabServiceOverrideTest` (merge + brak mutacji prefabu), `PrefabEntityBuilderOverrideTest` (end-to-end prefab → encja). Dok.: [architektura-map.md](architektura-map.md#per-instancyjne-overridey-komponentów-comp) + [architektura-zasobow-i-konfiguracji-prefaby.md](architektura-zasobow-i-konfiguracji-prefaby.md). Żywy przykład na mapie `dodger_test`: obiekt `zombie_standard` dostał `comp.LootDrop.prefab = PICKUP_medkit` z `chance = 1`, więc ta jedna jednostka zawsze zostawia apteczkę, a wrogowie z tamtejszego spawnera dropią domyślnie. Przy okazji dwie naprawy tam znalezione: spawner mapy miał `requiresSighting = true`, przez co po zabiciu jedynego wroga nie odradzał nikogo, dopóki jakiś wróg nie zobaczył gracza (`PLAYER_LAST_POS` ustawia dopiero `SpottedPlayerAction`) — teraz `false`; oraz `TiledMapLoader.createSpawner` nie przepisywał właściwości `interval` do `SpawnerComponent.originalInterval`, więc `SpawningSystem` po pierwszej klatce podmieniał interwał z mapy na domyślne 5 s. Zweryfikowane w działającej grze (logi: `Map object 'zombie_standard' overrides components [LootDrop]`, `Player used item medkit (effect=HEAL)`, 12 spawnów co ~5 s w miarę zabijania).
- [x] **Podsumowanie po zakończeniu mapy (end-of-map stats)** — po `MapCompletedEvent` `PlayState` pokazuje podsumowanie (wielolinijkowy `MessageEvent` renderowany przez HUD `center_message`): nagłówek `MAP COMPLETE!`/`GAME COMPLETE!`, łączny `Score` (sesja) oraz `Kills`/`Accuracy` z tej mapy (`PlayerStatsComponent`). Gra czeka na `RESTART` (SPACE) → następna mapa (`LoadingState`) lub menu przy ostatniej (`resetSession`). Natychmiastowe przejście `pendingMapTransition` zastąpione bramą `awaitingSummaryContinue`. Reużyty mechanizm komunikatów — bez nowej grafiki/stanu UI. Na czas podsumowania **świat jest zamrożony** (`Engine.setPaused` — pomija systemy gameplay, dalej renderuje UI/świat), więc brak zadawania/otrzymywania obrażeń, podnoszenia pickupów i interakcji. **Przyciemnienie ekranu** pod trwałym komunikatem (podsumowanie/game-over) jest **konfigurowalne w HUD** (`hud-layout.json → messageBackdrop`: `enabled`/`color`/`opacity`, per-mapa; schemat + przewodnik zaktualizowane).
- [x] **Scoring: persystencja per sesja + popup + zawężenie hit-score** — trzy dopięcia systemu punktacji:
  1. **Per-sesja**: wynik przenosi się między mapami. Nośnik `GameStateManager.sessionScore`/`sessionKills` (bo `GameContext`/`EntityManager` są tworzone od nowa na każdą mapę) — `PlayState` przechwytuje wynik gracza przy przejściu mapy i przywraca na świeżym graczu; `resetSession()` przy nowej grze (`MenuState`) i restarcie po śmierci. Save/load i tak zachowuje wynik (generyczna serializacja `ScoreComponent`).
  2. **Hit-score tylko dla wrogów**: `PlayerStatsSystem.onHit` dodaje punkty tylko gdy ofiara ma `AIComponent` — trafienia w niszczalne obiekty/propy z `HealthComponent` już nie punktują.
  3. **Popup punktów przy zabiciu**: pływający „+punkty" (niebieski) nad ofiarą via `EntityFactory.createScorePopup`, przełącznik `GameplayConfig.showScorePopup` (domyślnie `true`).
  Nowe testy: `PlayerStatsSystemTest.hitOnNonEnemyDoesNotAwardScore`, `DamageSystemTest.testScorePopup{Shown,NotShown}`. Schemat + dokumentacja (§5.1) zaktualizowane.
- [x] **Punkty za trafienie we wroga (`scoreOnHit`)** — trafienie wroga przez gracza (nie tylko zabicie) dodaje punkty. `PlayerStatsSystem.onHit` przyznaje `GameplayConfig.hitScore` do `ScoreComponent` gracza, gdy `scoreOnHit` włączone. Flaga **domyślnie `true`** (na życzenie — gra jej używa), `hitScore` domyślnie 10; można wyłączyć w `game.json`. Zabicie nadal daje osobno punkty za kill (`ScoreValue`/`defaultKillScore`). Guardy `gameplay != null`/`score != null` (bezpieczne dla mocków). Testy w `PlayerStatsSystemTest` (włączone/wyłączone) + schemat/dokumentacja.
- [x] **Punktacja per typ wroga (`ScoreValue`)** — sztywne `+100` zastąpione: `DamageSystem` przyznaje punkty z komponentu `ScoreValueComponent` ofiary, a przy jego braku z `GameplayConfig.defaultKillScore` (domyślnie 100). Nowy komponent `ScoreValue` (rejestrowany w `PrefabService`), przykłady w prefabach: `ENEMY_spider_robot`=300, `ENEMY_zombie_runner`=60 (reszta na domyślnej — do dostrojenia). To warstwa 1 hierarchii punktacji; override per-mapa/instancja pojedzie na wspólnym zadaniu „właściwości TMX → komponenty". Test `testScoringUsesPerEnemyScoreValue` + schemat/dokumentacja (`defaultKillScore`). (Punkty za trafienie — Q2 — w backlogu jako `scoreOnHit`.)
- [x] **System punktowania (scoring) — gracz zdobywa punkty** — `ScoreComponent` podpięty do gracza w `EntityFactory.createPlayer`, więc `score.score`/`kills` są śledzone (inkrementacja w `DamageSystem` na zabójstwie) i pokazywane na HUD (element `score_wave` odsłonięty, na razie tylko linia `SCORE`). **Odsprzęgnięto tryb fal**: `WaveSystem` bramkowany nową flagą `GameplayConfig.waveMode` (domyślnie `false`) zamiast samą obecnością `ScoreComponent` — scoring nie włącza już fal na żadnej mapie. `getCurrentWave` w `SpawningSystem` daje teraz 1 zamiast 0, ale bez wpływu (żadna mapa nie używa `minWave>0`). Nowy `WaveSystemTest` (bramka on/off) + schemat/dokumentacja (`waveMode`). Linia `WAVE` na HUD usunięta do czasu implementacji trybu fal.
- [x] **Drop health przez wrogów + prefab `PICKUP_health`** — utworzono prefab `PICKUP_health` (komponent `HealthPickup: { amount: 25 }`, atlas `health_and_ammo.atlas` region `health-red`). Rozszerzono `DamageSystem.spawnEnemyLoot`: przed dropem ammo sprawdzana jest szansa `healthDropChance` (domyślnie **10%**) na upuszczenie `healthPickup`; health ma priorytet — jeden pickup na zabójstwo. Nowe pola `GameplayConfig.healthDropChance`/`healthPickup` (+ schemat). Test `testLootDropHealthChanceTakesPriorityOverAmmo`; test ammo zizolowany (`healthDropChance=0`).
- [x] **Drop lootu przez wrogów po śmierci (Hybryda 3+4)** — wróg zabity przez gracza dropi pickup. **Domyślnie (Opcja 3)**: amunicja pasująca do broni, którą gracz zabił wroga — mapa `ammoId → prefab PICKUP_` w `GameplayConfig.ammoPickups` (domyślnie 9mm/energy/napalm). **Override per-wróg (Opcja 4)**: komponent `LootDropComponent` (`prefab` + `chance`) na prefabie wroga ma pierwszeństwo. Config-driven: `enemyLootDrop` (gate) + `enemyDropChance`. Spawn przez `EntityFactory.instantiate(EntityRole.PICKUP, …)`; strona zbierania (`ItemPickupSystem` + prefaby `PICKUP_*`) już działała. Logika w `DamageSystem.spawnEnemyLoot`, nowy `LootDropComponent` (zarejestrowany w `PrefabService`), schemat `gameplay_config`. 3 testy w `DamageSystemTest` (default/override/gate off). Ograniczenia: brak dropu health do czasu prefaba `PICKUP_health`; bronie bez wpisu w `ammoPickups` (grenade_40mm/c4/landmine, rocket) nie dropią.
- [x] **Konfigurowalny HUD (hud-layout.json)** - Zaimplementowano system konfiguracji HUD za pomocą plików JSON zamiast sztywnych pozycji w kodzie.
  - System obsługuje różne typy elementów: text, text_group, bar, panel, icon
  - Zaimplementowano system pozycjonowania z kotwicami (anchors)
  - Silnik template do przetwarzania placeholderów ({health.hp}, {weapon.name}, itp.)
  - Hierarchia ładowania: map-specific → global → fallback
  - Pełna integracja z UISystem przy zachowaniu backwards compatibility
  - Dokumentacja: [docs/hud-layout-guide.md](hud-layout-guide.md)
  - Plan implementacji: [docs/tasks/feature-configurable-hud.md](tasks/feature-configurable-hud.md)
- [x] **System zapisu i odczytu stanu gry (Save/Load)**
- [x] **Bossowie** (Implementacja ENEMY_spider_robot z unikalną skalą i wzorcami ataku)
- [x] **System Dialogowy i Fabularny** (Interakcje z NPC, wyświetlanie tekstu, wybory gracza)
  collapsed:: true
  - [x] **Implementacja wczytywania czcionki z pliku konfiguracyjnego mapy**
- [x] **Rozbudowa wizualnego feedbacku (Juiciness)**
  collapsed:: true
  - [x] Shake kamery (`CameraShakeComponent`) przy wystrzałach i obrażeniach
  - [x] Wskaźniki obrażeń (`Damage Numbers`) nad celami (skalowane i kolorowane dynamicznie względem HP celu)
  - [x] Efekt `hitFlash` (rozbłyski trafienia) dla renderera (wbudowane w renderowanie jednostek)
- [x] **Naprawa renderowania polskich znaków na HUD** (Użycie czcionki FreeType (Noto Sans) z obsługą polskich znaków diakrytycznych w nazwach broni)
- [x] **Optymalizacja logiki i feedbacku pocisków**
  collapsed:: true
  - [x] Implementacja flagi `friendlyFire`: Pociski sojusznicze nie zadają obrażeń, gdy flaga jest wyłączona.
  - [x] Naprawa wyświetlania `Damage Numbers`: Wskaźniki pojawiają się tylko przy faktycznym zadaniu obrażeń.
  - [x] Implementacja logiki `cleanShotOnly`: AI sprawdza linię ognia (ściany, sojusznicy) przed oddaniem strzału.
- [x] **Zaawansowana AI i "Squad Tactics"**
- [x] System `Blackboard` dla współdzielenia informacji przez AI (np. pozycja gracza)
- [x] Dynamiczne zachowania oparte na HP (ucieczka/szał poniżej 20% HP)
- [x] Implementacja systemu Drzew Zachowań (Behavior Trees) i dokumentacja (docs/behavior-trees.md)
- [x] **Gossip System (Powiadamianie AI)**: Implementacja telepatycznego (globalnego) i wzrokowego (LoS) systemu powiadamiania o pozycji gracza przy użyciu `Blackboard`.
- [x] **Modularne Drzewa Zachowań**: Refaktoryzacja `BehaviorTreeComponent` na listę `treePaths` w celu kompozycji zachowań.
- [x] **Debugowanie AI**: Wskaźnik linii wzroku (Sight Line) oraz konfiguracja debugowania w `engine.toml`.
- [x] **Uzupełnienie brakujących zasobów (Asset Completion)** (Dźwięki dla Zombie/Bazy, atlasy dla Spider Robota, skiny żołnierza)
- [x] **Centralna konfiguracja sterowania (Input Mapping)**
- [x] **Zaprojektowanie nowych typów broni**:
  - [x] Podkładany, zdalnie odpalany ładunek wybuchowy.
  - [x] Wyrzutnia granatów (granaty odbijające się od ścian/obiektów, wybuch czasowy 2-3s).
  - [x] Miotacz płomieni.
  - [x] Lightning gun (promień zadający obrażenia i spowalniający cel).
   collapsed:: true
    - [x] Stworzyć dedykowany katalog dla Lightning Gun w assets/entities/prefabs/WEAPON_lightning_gun/.
    - [x] Skonfigurować ID (lightning_gun), ikony i dźwięki bazowe.
    - [x] Zaimplementować renderowanie promienia (początek w lufie, konfiguracja offsetu dla trybów PROCEDURAL i SPRITE).
    - [x] Dodać animację/teksturę promienia wraz z efektami specjalnymi.
    - [x] Wstawić dodatkowe dźwięki (IDLE, RELOAD, EMPTY/NO_AMMO).
    - [x] Weryfikacja Lightning Gun: przetestowanie przeskoku prądu między żywymi celami oraz "przeskoku" na trupy (zachowanie pożądane).
  - [x] Mina przeciwpiechotna.
- [x] **System filtrowania kolizji (Bitmaski)**
  collapsed:: true
  - [x] Implementacja warstw i masek kolizji.
  - [x] Dynamiczne przypisywanie kategorii dla pocisków (PLAYER_PROJ/ENEMY_PROJ).
  - [x] Rozwiązanie problemu kolizji pocisków (pociski gracza nie niszczą się nawzajem).
- [x] **Weryfikacja kolizji ENEMY** (Diagnoza "przyklejania się" jednostek do narożników ścian; sprawdzenie wpływu poprawek związanych z błędnym ślizganiem się pocisków po ścianach)
- [x] **Weryfikacja efektów krwi i zwłok** (Testowanie czasu utrzymywania się plam krwi i zwłok; upewnienie się, że zmiany są zgodne z oczekiwaniami)
  collapsed:: true
  - [x] Weryfikacja: Czy ślady po kulach na ścianach mają poprawny kolor (nie czerwony)?
  - [x] Weryfikacja: Czy czas trwania plam krwi Spider_robot po zranieniu oraz po zabiciu jest zgodny z konfiguracją (zwiększony czas wyświetlania)?
- [x] **Naprawa dziedziczenia w PrefabService** (Zastąpione nowym systemem kompozycyjnym/szablonami)
- [x] **Usprawnienia fizyki i kolizji jednostek**
  collapsed:: true
  - [x] Problem: Jednostki (ENEMY/PLAYER) mogły wypychać się nawzajem poza granice mapy (w ściany).
  - [x] Rozwiązanie: Rozszerzenie interfejsu `GameMap` o `isAreaWalkable` i uwzględnienie weryfikacji granic w `resolveOverlap`.
- [x] **Naprawa podwójnego renderowania pocisków**: Naprawiono błąd, w którym byty z `RendererComponent` były renderowane dwukrotnie (proceduralnie i przez sprite).
- [x] **Urozmaicenie typów pocisków**
  collapsed:: true
  - [x] Cel: Stworzenie unikalnych prefabrykatów pocisków dla różnych broni.
  - [x] Parametry do zróżnicowania: rozmiar grafiki/kolizji, kolorystyka (rozbłyski i ślady), prędkość lotu oraz siła rażenia (damage).
- [x] **System dźwięków otoczenia (Ambient Soundscape)** (Zapętlone i losowe dźwięki tła mapy: szum deszczu, burza, odgłosy natury)
- [x] **Architektura tekstur**
- [x] **Profesjonalny System Logowania**
- [x] **Konfigurowalny Celownik** (Wielkość i kolor w rendering.toml)

## Etap 11: Optymalizacja i Stabilizacja (ZAKOŃCZONE)

- [x] **Podniesienie wersji LibGDX do 1.14.0**
- [x] **Weryfikacja formatu plików konfiguracyjnych (night-config)**
- [x] **System wielu różnych broni**
- [x] **Dostrajanie fizyki i kolizji (sub-stepping)**
- [x] **Obiekty typu amunicja/apteczka (isWalkable=true)**
- [x] **Zweryfikować system trigger-ów**
- [x] **Zaprojektować strukturę katalogu mapy**
- [x] **Automatyczne usuwanie pocisków po uderzeniu w ścianę**
- [x] **Refaktoryzacja kodu (Clean Code)**
- [x] **Ujednolicenie JSON/Serialization**
- [x] **Izolacja zasobów Map (Asset Isolation)**
- [x] **Profiler Wydajności**
- [x] **Usprawnienie ładowania zasobów**
- [x] **Relokacja weapons.json**
- [x] **Konfiguracja ścieżek w kodzie**
- [x] **Konwencja nazewnicza trigger-ów**
- [x] **Zatrzymywanie dźwięków po mapie**
- [x] **Aktualizacja dokumentacji docs/**
