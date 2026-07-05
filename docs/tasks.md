# Lista zadań — Silnik Gry Shooter (Architektura ECS)

## Etap 17: Dokumentacja
- [ ] Uzupełnić placeholdery `[...]` w `docs/ARCHITECTURE.md` (sekcje: ECS rationale, 
      Blackboard/Gossip, weapon dispatch strategy, rendering selection, service wiring, 
      map config.json schema, data flow, AI decision loop)
- ## Etap 16: Refactoring
- [x] **Rail_gun wskaźnik obrażeń** Broń wyświetla wskaźnik zadawanych obrażeń tylko w przypadku śmiertelnego trafienia. Zadawane obrażenia powinny być wyświetlane zawsze.
  id:: 6a453763-6b53-45df-b41a-6e916fd3bd54
- [ ] **Weryfikacja klas** `pl.shooter.util.JsonService` vs `pl.shooter.engine.config.JsonService` — dwie klasy o tej samej nazwie w różnych packageach. Potencjalny bałagan.
- [ ] **Weryfikacja i stworzenie wspólnego pakietu utils** Być może należy zmergować te pakiety w jeden: `pl.shooter.engine.utils` i `pl.shooter.engine.utils`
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
- ## Etap 15: Quality Assurance i System Testowy (ZAKOŃCZONE)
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
- ## Etap 14: System Broni i Amunicji 2.0 (ZAKOŃCZONE)
- [x] **Refaktoryzacja "Direct State"** (Usunięcie encji amunicji na rzecz liczników w WeaponComponent)
- [x] **Synchronizacja HUD** (Bezpośredni odczyt stanu broni i inwentarza, poprawa czytelności tła)
- [x] **Dynamiczny Muzzle Flash** (Efekt wylotowy przywiązany do postaci, obsługujący rotację i offsety)
- [x] **Debouncing Dźwięków** (Blokada spamu reload i empty_magazine, konfigurowalne opóźnienie w engine.toml)
- [x] **Usprawnienia Railguna** (Wizualizacja promienia, zasięg, dynamiczny kolor wiązki)
- [x] **Optymalizacja Inwentarza** (Uproszczona mapa ammoCounts, usunięcie AmmoComponent)
- [x] **Aktualizacja Schematów JSON i Dokumentacji** (Pełna zgodność docs/ z kodem)
- [x] **Nowy stan jednostek: TAUNT** (Dodanie animacji i dźwięków "poniżania" przeciwnika po zabójstwie lub przy celebracji)
- ## Etap 13: Standaryzacja Wizualna i Balans (ZAKOŃCZONE)
- [x] **Upgrade do rozdzielczości 1080p** (Dynamiczne skalowanie HUD i czcionek)
- [x] **Model Hybrydowy Renderera** (Pełna zgodność wszystkich 11 prefabów z trybem PROCEDURAL i SPRITE)
- [x] **Refaktoryzacja Stanów Animacji** (Ujednolicenie MOVE, MELEE, SHOOT, DIE w kodzie i konfigach)
- [x] **System Balansu Obrażeń** (Komponent Attack z mnożnikiem `damageMultiplier`)
- [x] **Usprawnienia AI dużych jednostek** (Dynamiczna separacja kolizji, auto-przeładowanie broni)
- [x] **Wizualny wskaźnik orientacji (Debug Forward Line)**
- [x] **Nowe narzędzie: AtlasBuilder** (Automatyczne pakowanie tekstur przy użyciu libGDX TexturePacker)
- ## Etap 12: Mechaniki Zaawansowane i Content (W TRAKCIE)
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
- [ ] **Zaprojektowanie nowych typów broni**:
	- [ ] Podkładany, zdalnie odpalany ładunek wybuchowy.
	- [ ] Wyrzutnia granatów (granaty odbijające się od ścian/obiektów, wybuch czasowy 2-3s).
	- [x] Miotacz płomieni.
	- [x] Lightning gun (promień zadający obrażenia i spowalniający cel).
	  collapsed:: true
		- [x] Stworzyć dedykowany katalog dla Lightning Gun w assets/entities/prefabs/WEAPON_lightning_gun/.
		- [x] Skonfigurować ID (lightning_gun), ikony i dźwięki bazowe.
		- [x] Zaimplementować renderowanie promienia (początek w lufie, konfiguracja offsetu dla trybów PROCEDURAL i SPRITE).
		- [x] Dodać animację/teksturę promienia wraz z efektami specjalnymi.
		- [x] Wstawić dodatkowe dźwięki (IDLE, RELOAD, EMPTY/NO_AMMO).
	- [x] Weryfikacja Lightning Gun: przetestowanie przeskoku prądu między żywymi celami oraz "przeskoku" na trupy (zachowanie pożądane).
	- [ ] Mina przeciwpiechotna.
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
- [ ] **Weryfikacja logiki AI dla jednostek ENEMY (Gossip System)**: Przetestowanie i zweryfikowanie działania systemu powiadamiania AI na mapach testowych:
	- [ ] `gossip_test_los`
	- [ ] `gossip_test_telepath`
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
- [ ] **Konfigurowalny HUD (hud-layout.json)** (Zaprojektować konfigurację HUD za pomocą plików hud-layout.json zamiast sztywnych pozycji w kodzie)
- [ ] **System teł animowanych (Parallax/Edge backgrounds)** (Generowanie animowanych teł poza krawędziami mapy: deszcz, woda, las, poruszająca się trawa)
- [x] **System dźwięków otoczenia (Ambient Soundscape)** (Zapętlone i losowe dźwięki tła mapy: szum deszczu, burza, odgłosy natury)
- [x] **Architektura tekstur**
- [x] **Profesjonalny System Logowania**
- [x] **Konfigurowalny Celownik** (Wielkość i kolor w rendering.toml)
- [ ] **Rozbudowa systemu pogody/cyklu dnia i nocy**:
	- [ ] Dynamiczne oświetlenie (cykl dzień/noc).
	- [ ] Efekty pogodowe (deszcz, śnieg, mgła) wpływające na widoczność i rozgrywkę.
- [ ] **System przedmiotów i ekwipunku**:
	- [ ] Konfigurowalny (.json) interfejs użytkownika do zarządzania ekwipunkiem (inventory UI).
	- [x] Wyrzucanie/podnoszenie przedmiotów.
- [ ] **Bardziej zaawansowane zachowania AI**:
	- [ ] AI unikające granatów/obszarowych ataków (Area Denial Avoidance).
	- [ ] AI chowające się za osłonami (Cover-based AI).
	- [ ] Koordynacja ataków między jednostkami AI (Squad Tactics).
- [ ] **System postępów i statystyk gracza**:
	- [x] Podstawowe statystyki (zabójstwa, śmierci, celność).
	- [ ] Generowanie statystyk po zakończeniu mapy.
	- [ ] Generowanie statystyk po zakończeniu gry (śmierć gracza, decyzja gracza, ukończenie gry).
	- [ ] System punktacji i tabeli wyników.
	- [ ] Wyświetlanie statystyk na ekranie (po zakończeniu mapy/gry).
- ## Etap 11: Optymalizacja i Stabilizacja (ZAKOŃCZONE)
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
