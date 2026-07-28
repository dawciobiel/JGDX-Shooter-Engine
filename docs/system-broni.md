# Dokumentacja Silnika: System Ekwipunku i Broni

Ten dokument opisuje architekturę oraz proces dodawania nowych broni, amunicji oraz powiązanych z nimi zasobów (grafika, dźwięki) do silnika.

## 1. Struktura Katalogów

System opiera się na spójnej strukturze plików w `assets/`.

- **Prefaby Broni**: `assets/entities/prefabs/WEAPON_<nazwa_broni>/config.json`
- **Prefaby Amunicji**: `assets/entities/prefabs/PICKUP_<nazwa_amunicji>/config.json`
- **Prefaby Pocisków**: `assets/entities/prefabs/PROJECTILE_<nazwa_pocisku>/config.json`
- **Ikony HUD**: `assets/ui/icons/<ikona>.png` — w prefabie `iconPath` to sama nazwa pliku
- **Celowniki**: `assets/ui/crosshairs/<plik>.png` — w prefabie `crosshairPath` to `crosshairs/<plik>.png`
- **Tekstury broni**: `assets/data/textures/weapons/<nazwa_broni>/<tekstura>.png`
- **Dźwięki**: `assets/audio/entities/weapons/<nazwa_broni>/<akcja>.wav`, z wariantem
  domyślnym o poziom wyżej (`assets/audio/entities/weapons/<akcja>.wav`)

> Wcześniejsze wydania tej dokumentacji opisywały drzewo `assets/global/…`, którego
> nie ma od refaktoryzacji układu assetów. Nazwy pól w prefabach rozwiązuje
> `AssetService` — `iconPath`/`crosshairPath` przez `KEY_TO_CATEGORY`, pozostałe
> ścieżki względem korzenia `assets/`.

## 2. Pliki Konfiguracyjne (JSON)

Każdy plik konfiguracyjny (prefab) musi posiadać strukturę `version` oraz `data`. Aby ułatwić edycję
i uniknąć błędów, w katalogu `docs/schemas/` znajdują się pliki **JSON Schema**, które definiują
poprawną strukturę dla każdego typu danych.

### Walidacja i Autouzupełnianie

Możesz podpiąć te schematy w swoim IDE (IntelliJ IDEA, VS Code), aby uzyskać podpowiedzi oraz natychmiastowe sprawdzanie poprawności pól podczas edycji plików JSON.

Dostępne schematy:

- `docs/schemas/projectile.schema.json` - dla pocisków.
- `docs/schemas/weapon.schema.json` - dla broni.
- `docs/schemas/character.schema.json` - dla postaci (gracz, wrogowie).

### A. Broń (`WeaponPrefab`)

Definiuje statystyki, dźwięki i powiązania z amunicją.

- `id`: Unikalny identyfikator broni.
- `ammoId`: Klucz identyfikujący amunicję w ekwipunku (np. `"AMMUNITION_9mm_regular"`).
- `stats`: FireRate, Spread, MagazineSize, Recoil, MaxRange.
- `audio`: Ścieżki do `shootSound`, `reloadSound`, `emptySound` (wymagany przedrostek `assets/`).
- `visuals`: `muzzleFlashParticle`, `muzzleOffset` (przesunięcie punktu wystrzału),
  `shakeIntensity`, `shakeDuration` (parametry wstrząsu kamery), `beamWidth` (szerokość promienia
  dla broni typu Raycast), `crosshairPath` (ścieżka do grafiki celownika dla tej broni).

### B. Amunicja (Inventory)

Amunicja nie jest już osobnym encją w pamięci gracza. Jest przechowywana jako prosty licznik (liczba całkowita) w `InventoryComponent` pod kluczem odpowiadającym folderowi amunicji.

### C. Pocisk (`ProjectilePrefab`)

Definiuje właściwości fizyczne pocisku w świecie gry.

- `damage`: Wartość obrażeń bezpośrednich.
- `speed`: Prędkość przemieszczania.
- `lifetime`: Czas życia pocisku w sekundach.
- `statusEffectType`: Typ efektu nakładanego przy trafieniu (np. `BURNING`).
- `statusEffectValue`: Wartość efektu (np. DPS dla podpalenia).
- `statusEffectDuration`: Czas trwania efektu w sekundach.
- `tags`: Lista tagów (np. `["fire", "plasma", "explosive", "remote", "c4", "landmine", "trap", "grenade"]`).
- `behavior`: Strategia zachowania (`STANDARD`, `PIERCING`, `BOUNCING`, `EXPLODING`, `SPLITTING`).

#### Parametry BOUNCING (dla granatów)

- `maxBounces`: Maksymalna liczba odbić od ścian przed śmiercią pocisku.
- `bounceDamping`: Mnożnik prędkości po każdym odbiciu (0=brak energii, 1=brak strat).
- `fuseTimer`: Czas (w sekundach) do wymuszonego zniszczenia pocisku. Wartość ≤ 0 wyłącza zapalnik.

#### Parametry Broni Wybuchowych

- **Granaty**: Używają `behavior: "BOUNCING"` z `fuseTimer` do opóźnionego wybuchu po 2-3 sekundach.
- **C4**: Używają tagi `"remote"` i `"c4"` z `speed: 0` (stacjonarne) i dużym `lifetime`. Detonowane klawiszem `J`.
- **Miny**: Używają tagi `"landmine"` i `"trap"` z `speed: 0` (stacjonarne). Detonują przy kontakcie z wrogiem.

## 3. Rozrzut i Celność

Każda broń posiada parametr `spread` (rozrzut). Określa on maksymalny kąt odchylenia pocisku od idealnej linii celowania (w stopniach).

- Dla broni precyzyjnych (snajperki) wartość ta powinna wynosić `0.0` - `0.5`.
- Dla broni typu miotacz płomieni lub shotgun wartości mogą wynosić `10.0` - `20.0`.

## 4. Dodawanie broni do mapy

Aby broń była dostępna jako startowe wyposażenie na mapie, należy ją zdefiniować w `assets/world/maps/<mapa>/data/config.json` w sekcji `startingEquipment`:

```json
"startingEquipment": {
  "weapons": ["entities/prefabs/WEAPON_projectile_glock/config.json"],
  "ammo": { 
      "entities/prefabs/AMMUNITION_9mm_regular/config.json": 100
  }
}
```

## 4. Procedura dodawania nowej broni

1. **Pocisk**: Dodaj prefab pocisku w `assets/entities/prefabs/PROJECTILE_.../`.
2. **Broń**: Dodaj prefab broni w `assets/entities/prefabs/WEAPON_.../`. Ustaw `ammoId` na folder amunicji, z której ma korzystać.
3. **Zasoby**: Dodaj pliki graficzne (ikona HUD, tekstura pocisku) oraz dźwięki (shoot, reload, empty).
4. **Konfiguracja mapy**: Dodaj ścieżki do plików `.json` broni i amunicji w konfiguracji mapy.

*Uwaga: Silnik automatycznie oblicza rezerwę amunicji, odejmując pociski w magazynku od całkowitej puli zdefiniowanej w mapie.*

## 5. Podnoszenie i wyrzucanie przedmiotów (Pickup / Drop)

Gracz może ręcznie podnosić przedmioty leżące w świecie oraz wyrzucać aktualnie trzymaną broń. Obsługuje to `ItemPickupSystem`.

### Sterowanie

Klawisze są zdefiniowane w konfiguracji wejścia (`assets/data/configs/input.toml` – nadpisania użytkownika oraz `assets/data/configs/input.json` – wartości domyślne):

- `pickupItemKeys` – podniesienie najbliższego przedmiotu w zasięgu (domyślnie `G`, kod `35`).
- `dropItemKeys` – wyrzucenie aktywnej broni (domyślnie `H`, kod `36`).

Akcje są zmapowane na `GameAction.PICKUP_ITEM` oraz `GameAction.DROP_ITEM`.

### Co można podnieść

`ItemPickupSystem` szuka najbliższego bytu w promieniu (`PICKUP_RADIUS`), który posiada `Transform`
oraz jeden z komponentów: `Weapon` (broń leżąca na ziemi), `AmmoPickup` lub `HealthPickup`. Byty
będące jednostkami (`Player`, `AI`), pociskami (`Projectile`) lub przedmiotami przyczepionymi
(`AttachedTo`) są ignorowane – dzięki temu nie można „podebrać” broni trzymanej przez przeciwnika.

- **Broń** – trafia do `InventoryComponent`. Jeśli `autoEquipOnPickup` jest włączone, staje się od razu bronią aktywną.
- **Amunicja** – zwiększa rezerwę w ekwipunku (`addAmmo`).
- **Apteczka** – leczy gracza do wartości `maxHp`.

### Wyrzucanie

Wyrzucenie usuwa aktywną broń z ekwipunku i tworzy jej reprezentację w świecie (przed graczem,
zgodnie z jego orientacją). Stan magazynka (`magazineAmmo`) jest zachowywany razem z bronią, dzięki
czemu po ponownym podniesieniu broń ma tyle samo nabojów. Do odtworzenia wyglądu broni na ziemi
wykorzystywane jest pole `WeaponComponent.sourcePrefab` (ścieżka prefabu, z którego broń powstała).

### Konfiguracja zachowania

Parametr `autoEquipOnPickup` w `assets/data/configs/game.json` (`data.autoEquipOnPickup`) decyduje, czy podniesiona broń jest automatycznie ustawiana jako aktywna:

```json
"data": {
  "autoEquipOnPickup": true
}
```

Schemat tego pola znajduje się w `docs/schemas/gameplay_config.schema.json`.

## 6. System Detonacji i Broni Wybuchowe

### Zdalna Detonacja

Silnik obsługuje zdalną detonację ładunków wybuchowych (C4) przez `DetonationSystem`:

- **Sterowanie**: Klawisz `J` (`GameAction.DETONATE`) detonuje wszystkie ładunki z tagami `"remote"` lub `"c4"`.
- **DetonationEvent**: Event emitowany przy detonacji, zawierający pozycję, obrażenia i ID właściciela.
- **Obrażenia obszarowe**: Eksplozje zadają obrażenia w promieniu 150px z falowaniem zależnym od odległości.
- **Knockback**: Wszystkie eksplozje generują knockback odsyłający cele od centrum wybuchu.

### Typy Broni Wybuchowych

#### Wyrzutnia Granatów

- **Pocisk**: Zachowanie `BOUNCING` z `fuseTimer: 3.0` (wybuch po 3 sekundach).
- **Fizyka**: Odbija się od ścian do 5 razy z tłumieniem energii (`bounceDamping: 0.7`).
- **Tagi**: `["explosive", "grenade"]`.

#### Zestaw C4

- **Pocisk**: Stacjonarny (`speed: 0`) z dużym `lifetime` (np. 300 sekund).
- **Detonacja**: Zdalna przez klawisz `J`.
- **Tagi**: `["explosive", "remote", "c4", "placeable"]`.

#### Mina Przeciwpiechotna

- **Pocisk**: Stacjonarna (`speed: 0`) z umiarkowanym `lifetime` (np. 60 sekund).
- **Detonacja**: Automatyczna przy kontakcie z wrogiem (obsługiwane przez `CollisionSystem`).
- **Tagi**: `["explosive", "landmine", "trap"]`.

### Integracja z Systemami

- **MovementSystem**: Emituje `DetonationEvent` przy wygaśnięciu `fuseTimer` (granaty).
- **CollisionSystem**: Emituje `DetonationEvent` przy kontakcie min z wrogami.
- **DetonationSystem**: Obsługuje zdalną detonację i aplikuje obrażenia obszarowe.
- **DamageSystem**: Podpisuje się na `DetonationEvent` (opcjonalnie - logika zrealizowana w DetonationSystem).
