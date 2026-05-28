# Dokumentacja Silnika: System Ekwipunku i Broni

Ten dokument opisuje architekturę oraz proces dodawania nowych broni, amunicji oraz powiązanych z nimi zasobów (grafika, dźwięki) do silnika.

## 1. Struktura Katalogów
System opiera się na spójnej strukturze plików w `assets/global/`.

- **Prefaby Broni**: `assets/global/prefabs/weapons/<nazwa_broni>.json`
- **Prefaby Amunicji**: `assets/global/prefabs/weapons/ammo/<nazwa_amunicji>.json`
- **Prefaby Pocisków**: `assets/global/prefabs/projectiles/<nazwa_pocisku>.json`
- **Ikony HUD**: `assets/global/textures/ui/icons/<ikona>.png`
- **Tekstury broni**: `assets/global/textures/weapons/<nazwa_broni>/<tekstura>.png`
- **Dźwięki**: `assets/global/audio/sfx/weapons/<nazwa_broni>/<akcja>.wav`

## 2. Pliki Konfiguracyjne (JSON)

Każdy plik konfiguracyjny (prefab) musi posiadać strukturę `version` oraz `data`. Aby ułatwić edycję i uniknąć błędów, w katalogu `docs/schemas/` znajdują się pliki **JSON Schema**, które definiują poprawną strukturę dla każdego typu danych.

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
- `visuals`: `muzzleFlashParticle`, `muzzleOffset` (przesunięcie punktu wystrzału), `shakeIntensity`, `shakeDuration` (parametry wstrząsu kamery).

### B. Amunicja (Inventory)
Amunicja nie jest już osobnym encją w pamięci gracza. Jest przechowywana jako prosty licznik (liczba całkowita) w `InventoryComponent` pod kluczem odpowiadającym folderowi amunicji.

### C. Pocisk (`ProjectilePrefab`)
Definiuje właściwości fizyczne pocisku w świecie gry.
- `baseDamage`: Wartość obrażeń.
- `speed`: Prędkość przemieszczania.
- `texturePath`: Ścieżka do grafiki pocisku.

## 3. Dodawanie broni do mapy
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
