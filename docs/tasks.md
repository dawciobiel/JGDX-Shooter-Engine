# Lista zadań — Silnik Gry Shooter (Architektura ECS)

> **Archiwum zrealizowanych zadań**: Zobacz [tasks-completed.md](tasks-completed.md) dla listy wszystkich zrealizowanych etapów i zadań.

## Etap 17: Dokumentacja
- [ ] Uzupełnić placeholdery `[...]` w `docs/ARCHITECTURE.md` (sekcje: ECS rationale, 
      Blackboard/Gossip, weapon dispatch strategy, rendering selection, service wiring, 
      map config.json schema, data flow, AI decision loop)

## Etap 16: Refactoring
- [ ] **Weryfikacja klas** `pl.shooter.util.JsonService` vs `pl.shooter.engine.config.JsonService` — dwie klasy o tej samej nazwie w różnych packageach. Potencjalny bałagan.
- [ ] **Weryfikacja i stworzenie wspólnego pakietu utils** Być może należy zmergować te pakiety w jeden: `pl.shooter.engine.utils` i `pl.shooter.engine.utils`

## Etap 12: Mechaniki Zaawansowane i Content (W TRAKCIE)
- [ ] **Weryfikacja logiki AI dla jednostek ENEMY (Gossip System)**: Przetestowanie i zweryfikowanie działania systemu powiadamiania AI na mapach testowych:
	- [ ] `gossip_test_los`
	- [ ] `gossip_test_telepath`
- [x] **Konfigurowalny HUD (hud-layout.json)** (Zaprojektować konfigurację HUD za pomocą plików hud-layout.json zamiast sztywnych pozycji w kodzie)
  - Szczegółowy plan: [docs/tasks/feature-configurable-hud.md](feature-configurable-hud.md)
  - Przewodnik użytkownika: [docs/hud-layout-guide.md](../hud-layout-guide.md)
- [ ] **System teł animowanych (Parallax/Edge backgrounds)** (Generowanie animowanych teł poza krawędziami mapy: deszcz, woda, las, poruszająca się trawa)
- [ ] **Rozbudowa systemu pogody/cyklu dnia i nocy**:
	- [ ] Dynamiczne oświetlenie (cykl dzień/noc).
	- [ ] Efekty pogodowe (deszcz, śnieg, mgła) wpływające na widoczność i rozgrywkę.
- [ ] **System przedmiotów i ekwipunku**:
	- [ ] Ekwipunek gracza (inventory UI)
	- [ ] System przedmiotów (pickup, drop, use)
- [ ] **Zaawansowane zachowania AI**:
	- [ ] Flanking manewry (objechanie przeciwnika)
	- [ ] Retreat/Regroup (wycofanie się i regrupacja)
	- [ ] Cover system (korzystanie z osłon)
- [ ] **System progresji gracza**:
	- [ ] Statystyki postaci (XP, poziomy, umiejętności)
	- [ ] System punktowania (scoring system)
	- [ ] Podsumowanie po zakończeniu mapy (end-of-map stats)
