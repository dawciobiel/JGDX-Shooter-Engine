# Lista zadań — Silnik Gry Shooter (Architektura ECS)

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
- [ ] **Optymalizacja logiki i feedbacku pocisków**
    - Rozstrzygnięcie: Czy pocisk jednostki ENEMY powinien ulegać kolizji z innymi jednostkami ENEMY (obecnie blokuje pocisk, ale nie zadaje obrażeń)?
    - Naprawa wyświetlania `Damage Numbers`: Wskaźniki powinny pojawiać się tylko wtedy, gdy obrażenia zostały faktycznie zadane (obecnie pojawiają się nawet przy "przyjacielskim ogniu" między AI).
    - *Uwaga*: Czy wprowadzić w silniku flagę `friendlyFire`, która decydowałaby o zachowaniu pocisków i zadawaniu obrażeń sojusznikom?
    - *Uwaga*: Czy wprowadzić flagę `friendlyAwareShooting` (lub `cleanShotOnly`), która powstrzymywałaby wrogów przed strzałem, jeśli na linii ognia znajdują się sojusznicy lub przeszkody terenowe?
- [ ] **Zaawansowana AI i "Squad Tactics"**
    - System `Blackboard` dla współdzielenia informacji przez AI (np. pozycja gracza)
    - Dynamiczne zachowania oparte na HP (ucieczka/szał poniżej 20% HP)
- [x] **Uzupełnienie brakujących zasobów (Asset Completion)** (Dźwięki dla Zombie/Bazy, atlasy dla Spider Robota, skiny żołnierza)
- [x] **Centralna konfiguracja sterowania (Input Mapping)**
- [ ] **Wsparcie dla kontrolerów i Keymappingu**
- [x] **Weryfikacja kolizji ENEMY** (Diagnoza "przyklejania się" jednostek do narożników ścian; sprawdzenie wpływu poprawek związanych z błędnym ślizganiem się pocisków po ścianach)
- [ ] **Weryfikacja efektów krwi i zwłok** (Testowanie czasu utrzymywania się plam krwi i zwłok; upewnienie się, że zmiany są zgodne z oczekiwaniami)
- [x] **Naprawa dziedziczenia w PrefabService** (Zastąpione nowym systemem kompozycyjnym/szablonami)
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
