# Lista zadań — Silnik Gry Shooter (Architektura ECS)

## Etap 15: Quality Assurance i System Testowy (ZAKOŃCZONE)
- [x] **Testy jednostkowe (JUnit 5 / Mockito)**
    - **Logika fizyki i kolizji**:
        - [x] Boundary checks i walkability dla ruchu opartego na kafelkach/siatce.
        - [x] Detekcja kolizji: jednostki vs teren, jednostek vs jednostek.
        - [x] Poprawność i optymalność algorytmu A* (przypadki brzegowe).
        - [x] Logika Z-ordering i warstwowości renderowania.
    - **Logika gry**:
        - [x] Cykl życia jednostek: spawning/despawning (spójność stanu).
        - [x] Obliczenia obrażeń i zdrowia (mnożniki, pancerz).
        - [x] Walidacja akcji: koszty zasobów, cooldowny, efekty trafień.
        - [x] Maszyna stanów: poprawne przejścia (np. IDLE → MOVE → SHOOT).
    - **Renderowanie (Mocki)**:
        - [x] Obliczenia współrzędnych tekstur dla kafelków.
        - [x] Logika przycinania (culling) dla viewportu i granic kamery.
- [x] **Testy integracyjne (Scenariusze kompleksowe)**
    - [x] Sekwencja bojowa: od spawnu, przez ruch i atak, aż po śmierć jednostki.
    - [x] Interakcje wielu jednostek: unikanie przeszkód, rozwiązywanie nakładających się kolizji.
    - [x] Spójność pętli gry: Physics tick → Collision → Rendering update.
- [x] **Testy regresyjne i stabilności**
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
- [x] **System Balansu Obrażeń** (Komponent Attack z mnożnikiem `damageMultiplier`)
- [x] **Usprawnienia AI dużych jednostek** (Dynamiczna separacja kolizji, auto-przeładowanie broni)
- [x] **Wizualny wskaźnik orientacji (Debug Forward Line)**
- [x] **Nowe narzędzie: AtlasBuilder** (Automatyczne pakowanie tekstur przy użyciu libGDX TexturePacker)

## Etap 12: Mechaniki Zaawansowane i Content (W TRAKCIE)
- [x] **System zapisu i odczytu stanu gry (Save/Load)**
- [x] **Bossowie** (Implementacja ENEMY_spider_robot z unikalną skalą i wzorcami ataku)
- [x] **System Dialogowy i Fabularny** (Interakcje z NPC, wyświetlanie tekstu, wybory gracza)
    - [x] **Implementacja wczytywania czcionki z pliku konfiguracyjnego mapy**
- [x] **Rozbudowa wizualnego feedbacku (Juiciness)**
    - [x] Shake kamery (`CameraShakeComponent`) przy wystrzałach i obrażeniach
    - [x] Wskaźniki obrażeń (`Damage Numbers`) nad celami (skalowane i kolorowane dynamicznie względem HP celu)
    - [x] Efekt `hitFlash` (rozbłyski trafienia) dla renderera (wbudowane w renderowanie jednostek)
- [x] **Naprawa renderowania polskich znaków na HUD** (Użycie czcionki FreeType (Noto Sans) z obsługą polskich znaków diakrytycznych w nazwach broni)
- [x] **Optymalizacja logiki i feedbacku pocisków**
    - [x] Implementacja flagi `friendlyFire`: Pociski sojusznicze nie zadają obrażeń, gdy flaga jest wyłączona.
    - [x] Naprawa wyświetlania `Damage Numbers`: Wskaźniki pojawiają się tylko przy faktycznym zadaniu obrażeń.
    - [x] Implementacja logiki `cleanShotOnly`: AI sprawdza linię ognia (ściany, sojusznicy) przed oddaniem strzału.
- [x] **Zaawansowana AI i "Squad Tactics"**
    - [x] System `Blackboard` dla współdzielenia informacji przez AI (np. pozycja gracza)
    - [x] Dynamiczne zachowania oparte na HP (ucieczka/szał poniżej 20% HP)
    - [x] Implementacja systemu Drzew Zachowań (Behavior Trees) i dokumentacja (docs/behavior-trees.md)
- [x] **Uzupełnienie brakujących zasobów (Asset Completion)** (Dźwięki dla Zombie/Bazy, atlasy dla Spider Robota, skiny żołnierza)
- [x] **Centralna konfiguracja sterowania (Input Mapping)**
- [ ] **Wsparcie dla kontrolerów i Keymappingu**
- [x] **Weryfikacja kolizji ENEMY** (Diagnoza "przyklejania się" jednostek do narożników ścian; sprawdzenie wpływu poprawek związanych z błędnym ślizganiem się pocisków po ścianach)
- [x] **Weryfikacja efektów krwi i zwłok** (Testowanie czasu utrzymywania się plam krwi i zwłok; upewnienie się, że zmiany są zgodne z oczekiwaniami)
    - [x] Weryfikacja: Czy ślady po kulach na ścianach mają poprawny kolor (nie czerwony)?
    - [x] Weryfikacja: Czy czas trwania plam krwi Spider_robot po zranieniu oraz po zabiciu jest zgodny z konfiguracją (zwiększony czas wyświetlania)?
- [x] **Naprawa dziedziczenia w PrefabService** (Zastąpione nowym systemem kompozycyjnym/szablonami)
- [x] **Usprawnienia fizyki i kolizji jednostek**
    - [x] Problem: Jednostki (ENEMY/PLAYER) mogły wypychać się nawzajem poza granice mapy (w ściany).
    - [x] Rozwiązanie: Rozszerzenie interfejsu `GameMap` o `isAreaWalkable` i uwzględnienie weryfikacji granic w `resolveOverlap`.
- [x] **Optymalizacja interakcji pocisków**
    - [x] Problem: Po zestrzeleniu rakiety przez inny pocisk, w miejscu trafienia przez chwilę widoczna była nieruchoma tekstura rakiety.
    - [x] Rozwiązanie: Natychmiastowe usuwanie komponentów renderowania przy `FATAL_DAMAGE` oraz poprawa logiki `isDestructible`.
- [x] **Urozmaicenie typów pocisków**
    - [x] Cel: Stworzenie unikalnych prefabrykatów pocisków dla różnych broni.
    - [x] Parametry do zróżnicowania: rozmiar grafiki/kolizji, kolorystyka (rozbłyski i ślady), prędkość lotu oraz siła rażenia (damage).
- [ ] **Konfigurowalny HUD (hud-layout.json)** (Zaprojektować konfigurację HUD za pomocą plików hud-layout.json zamiast sztywnych pozycji w kodzie)
- [ ] **System teł animowanych (Parallax/Edge backgrounds)** (Generowanie animowanych teł poza krawędziami mapy: deszcz, woda, las, poruszająca się trawa)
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
