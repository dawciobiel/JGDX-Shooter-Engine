# Lista zadań — Silnik Gry Shooter (Architektura ECS)

> **Archiwum zrealizowanych zadań**: Zobacz [tasks-completed.md](tasks-completed.md) dla listy wszystkich zrealizowanych etapów i zadań.
>
> **Znane ograniczenia / zaakceptowane brzegi**: Zobacz [known-issues.md](known-issues.md) — rzeczy świadomie nienaprawiane teraz, wraz z warunkiem powrotu do tematu.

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
	- [x] Drop lootu przez wrogów po śmierci — **zrobione (Hybryda 3+4)**: domyślnie ammo pasujące do broni, którą gracz zabił wroga (mapa `ammoPickups` w `GameplayConfig`), z override per-wróg przez komponent `LootDropComponent`. Config-driven `enemyLootDrop`/`enemyDropChance`; spawn przez `EntityFactory.instantiate(EntityRole.PICKUP, …)`. Szczegóły: [tasks-completed.md](tasks-completed.md).
	- [x] **Prefab `PICKUP_health`** — utworzony (`HealthPickup: { amount: 25 }`, atlas `health_and_ammo.atlas`, region `health-red`) i podpięty pod drop: wrogowie z szansą `healthDropChance` (domyślnie 10%) upuszczają health po śmierci (health ma priorytet nad ammo). Config `healthDropChance`/`healthPickup` w `GameplayConfig`.
	- [ ] **Pickupy power-up** — nowe prefaby (wg konwencji `PICKUP_<nazwa>`): `PICKUP_movement_speed`, `PICKUP_immortality`, `PICKUP_quad_damage`, `PICKUP_invisibility`. Każdy to osobna mini-mechanika: wymaga nowego komponentu efektu (czasowy buff z timerem) + systemu stosującego i wygaszającego efekt (np. mnożnik prędkości, nietykalność, mnożnik obrażeń, niewidzialność dla AI). Data-driven czas trwania/siła w prefabie.
	- [ ] **Drop/komponenty per-instancja na mapie** — rozszerzyć `TiledMapLoader`, by nakładał komponenty na encję z właściwości obiektu TMX (np. właściwość `LootDrop` = ścieżka prefaba pickupa na konkretnej jednostce `ENEMY` na mapie), zamiast tylko na cały typ wroga przez prefab. Umożliwi „ten konkretny wróg na mapie dropi X" (per-instancja override `LootDropComponent`). Dziś loader czyta z obiektu tylko `prefab` + parametry spawnera; potrzebny generyczny mechanizm mapowania właściwości TMX → komponenty/override.
- [ ] **Zaawansowane zachowania AI**:
	- [ ] Flanking manewry (objechanie przeciwnika)
	- [ ] Retreat/Regroup (wycofanie się i regrupacja)
	- [ ] Cover system (korzystanie z osłon)
- [ ] **System progresji gracza**:
	- [ ] Statystyki postaci (XP, poziomy, umiejętności)
	- [ ] **System punktowania (scoring) — WAŻNE**: podpiąć `ScoreComponent` do gracza (jest zarejestrowany w `PrefabService` jako „Score", ale nigdy niedołączany), aby `score.score`/`kills` były śledzone i pokazywane na HUD (element `score_wave`, obecnie ukryty przez `visible: false`). **Odsprzęgnąć od trybu fal**: dziś `WaveSystem` jest bramkowany samą obecnością `ScoreComponent`, więc naiwne podpięcie włączyłoby spawn fal na każdej mapie — scoring musi działać niezależnie (np. osobna flaga trybu fal / bramka per-mapa). Przy włączaniu elementu HUD rozdzielić **SCORE** (teraz) od **WAVE** (później).
	- [ ] **Tryb fal (Wave mode / `WaveSystem`)** — *późniejszy etap tworzenia silnika*. Cykliczny spawn wrogów (survival) włączany per-mapa/config, nie globalnie. Wymaga wcześniejszego odsprzężenia od scoringu (patrz wyżej).
	- [ ] Podsumowanie po zakończeniu mapy (end-of-map stats)
