# Lista zadań — Silnik Gry Shooter (Architektura ECS)

## Etap 12: Mechaniki Zaawansowane i Content (PLANOWANE)
- [ ] **System zapisu i odczytu stanu gry (Save/Load)** (Uniwersalna architektura serializacji stanu świata i gracza)
- [ ] **Bossowie** (Nowe komponenty AI, paski zdrowia bossów, unikalne wzorce ataków)
- [ ] **System Dialogowy i Fabularny** (Interakcje z NPC, wyświetlanie tekstu, wybory gracza)
- [ ] **Uzupełnienie brakujących zasobów (Asset Completion)** (Ikony, avatary, tekstury, dźwięki i konfiguracje dla wszystkich typów broni)
- [x] **Centralna konfiguracja sterowania (Input Mapping)** (Stworzenie ustandaryzowanego pliku konfiguracyjnego dla klawiatury, myszy i GamePada z obsługą wielu klawiszy na akcję)
- [ ] **Wsparcie dla kontrolerów i Keymappingu** (Implementacja obsługi gamepadów oraz UI do zmiany klawiszy)
- [ ] **Trafiona postać powinna dostawać feedback po trafieniu pociskiem** (W przypadku trafienia wroga pociskiem, wróg powinien zostać odrzucony w kierunku zgodnym z torem lotu pocisku)
- [ ] **Architektura tekstur** (Zaprojektowanie ostatecznego formatu przechowywania tekstur dla obiektów)
- [ ] **System pocisków i ich wystrzeliwanie**
- [ ] **Wdrożenie poruszających się przeciwników (AI)**
- [ ] **Animacje stanu uszkodzenia obiektów statycznych**
- [ ] **Profesjonalny System Logowania**

## Etap 11: Optymalizacja i Stabilizacja (W TRAKCIE)
- [ ] **Task Management za pomocą GitHub Issue**
- [x] **Podniesienie wersji LibGDX do najnowszej stabilnej (1.14.0)**
- [x] **Weryfikacja formatu plików konfiguracyjnych**: (Zastosowano bibliotekę `night-config` dla TOML)
- [x] **System wielu różnych broni**
- [ ] **Wyłączyć pliki tekstur dla postaci i obiektów**
- [ ] **Zweryfikować elementy mapy, które da się zniszczyć**
- [ ] **Zweryfikować obiekty statyczne, które da się umieścić na mapie**
- [x] **Dostrajanie fizyki i kolizji** (Wdrożono sub-stepping dla pocisków)
- [x] **Obiekty typu amunicja lub apteczka powinny mieć właściwość `isWalkable` = `true`**
- [ ] **Zweryfikować system trigger-ów**
- [x] **Zaprojektować strukturę katalogu wraz z podkatalogami i plikami dla pojedynczej mapy**
- [x] **Automatyczne usuwanie pocisków po uderzeniu w ścianę**
- [ ] **Refaktoryzacja dokumentacji z katalogu `docs/`**
- [x] **Refaktoryzacja kodu (Clean Code)**
- [x] **Ujednolicenie JSON/Serialization** (Model `EntityPrefab` + `ConfigMapper`)
- [x] **Izolacja zasobów Map (Asset Isolation)**
- [ ] **Zarządzanie pamięcią**
- [x] **Profiler Wydajności** (Zaimplementowany, silnik wykazuje wysoką wydajność)
- [x] **Usprawnienie ładowania zasobów** (Zintegrowane z `MapService` i `ConfigService`)
- [x] **Relokacja `weapons.json`** (Teraz jako prefaby w `assets/shared/entities/weapons/`)
- [x] **Konfiguracja ścieżek w kodzie** (Zdefiniowane w `engine.toml`)
- [ ] **Konwencja nazewnicza trigger-ów**
- [ ] **Zatrzymywanie dźwięków po mapie**
- [ ] **Aktualizacja dokumentacji `docs/`**

## Etap 10: Architektura map i jednostek na mapie (ZAKOŃCZONE)
- [x] **Architektura aktywowania jednostek na mapie** (Przeniesiono spawnowanie do JSON mapy przez `MapService`)
- [x] **Architektura map** (System wczytywania `map.json` z obsługą atlasów kafelków i skalowania)
- [x] **Wybór mapy przed rozpoczęciem rozgrywki** (Menu wyboru poziomu)

## Etap 9: Szlify i Rozwój (ZAKOŃCZONE)
... (reszta bez zmian)
