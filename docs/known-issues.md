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
  przyszłą wiązkę. Ciągły ogień, który realnie istnieje (miotacz ognia), używa
  `PROJECTILE` + flagi `isSustained`. Żaden prefab nie deklaruje `CONTINUOUS`.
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
