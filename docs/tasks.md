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
	- [x] **Ekwipunek gracza (inventory UI)** — konfigurowalny hotbar (element HUD `slot_list`): bronie (numer 1–9 + magazynek), konsumpcyjne (ikona/kolor + licznik) i amunicja; data-driven w `hud-layout.json`, nadpisywalny per-mapa. Pełny przełączany overlay ekwipunku = ewentualny follow-up.
	- [x] **System przedmiotów (pickup, drop, use)** — pickup (**G**) i drop aktywnej broni (**H**) już istniały; dodano **use**: konsumpcyjne trzymane w plecaku (aktywny slot + cykl **X**, użycie **C**). Nowy komponent `UsableItem` (data-driven, efekt `HEAL`), `UsableItemSystem`, rozszerzony `InventoryComponent`, przykładowy prefab `PICKUP_medkit` (HEAL +25). Klawisze konfigurowalne w `input.toml`. HUD z aktywnym przedmiotem — follow-up. Dok.: [system-przedmiotow-konsumpcyjnych.md](system-przedmiotow-konsumpcyjnych.md)
	- [x] Drop lootu przez wrogów po śmierci — **zrobione (Hybryda 3+4)**: domyślnie ammo pasujące do broni, którą gracz zabił wroga (mapa `ammoPickups` w `GameplayConfig`), z override per-wróg przez komponent `LootDropComponent`. Config-driven `enemyLootDrop`/`enemyDropChance`; spawn przez `EntityFactory.instantiate(EntityRole.PICKUP, …)`. Szczegóły: [tasks-completed.md](tasks-completed.md).
	- [x] **Prefab `PICKUP_health`** — utworzony (`HealthPickup: { amount: 25 }`, atlas `health_and_ammo.atlas`, region `health-red`) i podpięty pod drop: wrogowie z szansą `healthDropChance` (domyślnie 10%) upuszczają health po śmierci (health ma priorytet nad ammo). Config `healthDropChance`/`healthPickup` w `GameplayConfig`.
	- [ ] **Pickupy power-up** — nowe prefaby (wg konwencji `PICKUP_<nazwa>`): `PICKUP_movement_speed`, `PICKUP_immortality`, `PICKUP_quad_damage`, `PICKUP_invisibility`. Każdy to osobna mini-mechanika: wymaga nowego komponentu efektu (czasowy buff z timerem) + systemu stosującego i wygaszającego efekt (np. mnożnik prędkości, nietykalność, mnożnik obrażeń, niewidzialność dla AI). Data-driven czas trwania/siła w prefabie.
	- [ ] **Drop/komponenty per-instancja na mapie** — rozszerzyć `TiledMapLoader`, by nakładał komponenty na encję z właściwości obiektu TMX (np. właściwość `LootDrop` = ścieżka prefaba pickupa na konkretnej jednostce `ENEMY` na mapie), zamiast tylko na cały typ wroga przez prefab. Umożliwi „ten konkretny wróg na mapie dropi X" (per-instancja override `LootDropComponent`). Dziś loader czyta z obiektu tylko `prefab` + parametry spawnera; potrzebny generyczny mechanizm mapowania właściwości TMX → komponenty/override.
- [x] **Pomoc — skróty klawiszowe (overlay)** ✅ (F1 przełącza, ESC zamyka, świat pauzowany; realne bindy przez `ControlsLegend`/`InputMapper.getKeysFor`; render w `UISystem` na `messageBackdrop`; toggle w `PlayState` przez `HelpEvent`; dok. [pomoc-sterowanie.md](pomoc-sterowanie.md)) — wyświetlany panel („kwadrat") z listą przypisanych klawiszy i ich akcji (mapowanie `GameAction` → klawisz z `InputConfig`), jako legenda/pomoc sterowania. Prezentacja w formie podobnej do podsumowania mapy: wyśrodkowany tekst na przyciemnionym tle (reuse `messageBackdrop`). Prawdopodobnie przełączany klawiszem (np. nowa akcja `HELP`/`F1`). Musi czytać realne bindy z configu (`input.toml`/`input.json`), a nie mieć zaszytych na sztywno.
- [ ] **Zaawansowane zachowania AI**:
	- [ ] Flanking manewry (objechanie przeciwnika)
	- [ ] Retreat/Regroup (wycofanie się i regrupacja)
	- [ ] Cover system (korzystanie z osłon)
- [ ] **System progresji gracza**:
	- [ ] Statystyki postaci (XP, poziomy, umiejętności)
	- [x] **System punktowania (scoring)** — `ScoreComponent` podpięty do gracza w `EntityFactory.createPlayer`; `score.score`/`kills` liczone przez `DamageSystem` i pokazywane na HUD (`score_wave` odsłonięty, tylko linia `SCORE`). Odsprzęgnięto od trybu fal — `WaveSystem` bramkowany flagą `GameplayConfig.waveMode` (domyślnie `false`) zamiast samą obecnością `ScoreComponent`.
	- [x] **`ScoreValue` per typ wroga** — wszystkie 9 prefabów `ENEMY_*` mają teraz `ScoreValue` (wcześniej tylko `spider_robot`=300 i `zombie_runner`=60). Dobrane wg siły wroga, w skali między tymi referencjami: `shambler`=50, `slow_raiden`=80, `shouter`=90, `marksman`=100, `telepath`=110, `dodger`=120, `sniper`=150. Wartości data-driven — łatwe do dostrojenia. Bez `ScoreValue` zabójstwo wpadłoby w domyślne `defaultKillScore` (100).
	- [ ] **Tryb fal (Wave mode / `WaveSystem`)** — *późniejszy etap*. Bramka `GameplayConfig.waveMode` już istnieje (domyślnie `false`). Do zrobienia: włączanie per-mapa/config (nie globalnie), przywrócenie linii `WAVE` na HUD (`score_wave`), balans i testy trybu.
	- [x] **Podsumowanie po zakończeniu mapy** — po ukończeniu mapy panel: łączny `SCORE` (sesja) + `KILLS`/`ACCURACY` z tej mapy, „Press SPACE to continue" → następna mapa (lub menu przy ostatniej).
