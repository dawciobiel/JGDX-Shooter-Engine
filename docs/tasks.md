# Lista zadań — Silnik Gry Shooter (Architektura ECS)

> **Archiwum zrealizowanych zadań**: Zobacz [tasks-completed.md](tasks-completed.md) dla listy wszystkich zrealizowanych etapów i zadań.
>
> **Znane ograniczenia / zaakceptowane brzegi**: Zobacz [known-issues.md](known-issues.md) — rzeczy świadomie nienaprawiane teraz, wraz z warunkiem powrotu do tematu.

## Etap 18: Jakość kodu i wydajność silnika

### Wydajność
- [ ] **Wydajność zapytań ECS** — `EntityManager.getEntitiesWithComponents(...)` robi liniowy skan po wszystkich encjach i alokuje nowy `ArrayList` na każde wywołanie; w gorących ścieżkach daje O(n²) (`CombatSystem.performRaycast`, `handleMeleeAttack`, `findNearestValidTarget`). Rozważyć indeks encji per typ komponentu (bitset/archetyp), cache zapytań i reużycie list. Sprzeczne z zasadą „bez alokacji w update()".
- [ ] **`EntityManager.getEntityById(int)` w O(1)** — zamienić liniowy skan na lookup po mapie `id → Entity`.
- [ ] **Alokacje w gorących ścieżkach walki** — `CombatSystem.getMuzzleWorldPos` tworzy `new Vector2` na każdy strzał, `fireLightning` `new HashSet` na strzał; rozważyć pooling/reużycie.

### Higiena kodu
- [ ] **Martwy/pusty kod** — puste metody `EntityFactory.createShellEjection/createHealthPickup/createAmmoBox` oraz nieużywana prywatna `ConfigService.loadExternalConfig`. Usunąć albo zaimplementować.
- [ ] **`CONTINUOUS` empty `case` in `CombatSystem.handleShoot`** — now documented in code; do NOT "clean it up". It is a deliberately kept leftover of the `fireContinuous()` path removed in `8df908b6`; sustained fire uses `PROJECTILE` + `isSustained`. Open decision: the long-term fate of the vestigial `CONTINUOUS` enum value (remove it, or implement a real continuous attack type). No weapon prefab currently uses it.
- [ ] **Konsolidacja pakietu eventów** — przenieść `HitEvent` i `HitNotificationEvent` z `pl.shooter.events` do `pl.shooter.engine.events` (spójność z pozostałymi 20 eventami).
- [ ] **Obronne kopiowanie współdzielonych stałych `Color`** — ten sam wzorzec, który spowodował znikanie żółtych numerów obrażeń (mutacja `Color.YELLOW` przez iskrę muzzle flash, naprawione w `528ae2c`), tkwi jeszcze utajony: `ProceduralCharacterRenderer` trzyma w polach `primaryColor`/`accentColor` fallback `Color.WHITE`/`Color.RED` (linie 21–28), a `DialogueUIStyle.textColor = Color.WHITE` (linia 11). Dziś tylko odczytywane (nie wybuchają), ale to ten sam footgun. Skopiować (`new Color(...)`) przy przypisaniu i przejrzeć kod pod kątem innych `= Color.<STAŁA>` trzymanych w polach.

### CI / Proces
- [ ] **CI: testy `project-inspector`** — dodać krok `./gradlew -p tools/project-inspector test` (standalone build jest dziś pomijany w `tests.yml`).
- [ ] **CI: guard na metadane** — regenerować metadane w CI i failować, gdy `docs/metadata` różni się od kodu.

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
