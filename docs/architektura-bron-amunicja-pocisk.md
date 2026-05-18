# Architektura Systemu Broni i Amunicji

Silnik wykorzystuje podejście komponentowe (ECS) do zarządzania uzbrojeniem. Zamiast dziedziczenia, używamy kompozycji komponentów, co pozwala na pełną elastyczność w projektowaniu broni.

---

# 1. Główne byty

## WEAPON
Encja posiadająca komponent `WeaponComponent` oraz `ActiveWeaponState`.
Definiuje:
- szybkostrzelność (`fireRate`)
- czas przeładowania (`reloadTime`)
- tryb przeładowania (`autoReload`)
- rozrzut (`spread`)

## AMMUNITION
Encja posiadająca komponent `AmmoPickupComponent` (dla pickupów) oraz logiczny wpis w `InventoryComponent` gracza/AI.

## PROJECTILE
Encja posiadająca `ProjectileComponent` oraz fizykę.

---

# 2. Model "Weapon → Ammo → Projectile"

Relacje łączymy poprzez tagi kompatybilności oraz ścieżki do prefabów.

## Przykładowy Prefab Broni
```json
{
  "version": "1.0.0",
  "type": "WEAPON",
  "components": {
    "Weapon": {
      "id": "pistol_m9",
      "name": "M9 Pistol",
      "allowedAmmoTags": ["bullet"],
      "fireModes": { "primary": "entities/prefabs/PROJECTILE_bullet/config.json" },
      "fireRate": 0.3,
      "magazineSize": 15,
      "autoReload": false,
      "reloadTime": 1.5
    }
  }
}
```

---

# 3. Kompatybilność (System Tagów)

Sprawdzenie, czy broń pasuje do amunicji odbywa się przez porównanie tagów:
```java
// W CombatSystem
if (weapon.allowedAmmoTags.contains(ammo.tag)) -> OK
```

---

# 4. Dodawanie nowej broni
1. **Pocisk**: Dodaj prefab pocisku w `assets/entities/prefabs/PROJECTILE_.../`.
2. **Amunicja**: Dodaj prefab amunicji w `assets/entities/prefabs/AMMUNITION_.../` (komponent `AmmoPickup`).
3. **Broń**: Dodaj prefab broni w `assets/entities/prefabs/WEAPON_.../` (komponent `Weapon`).
4. **Mapa**: Zarejestruj broń i amunicję w `startingEquipment` w `config.json` mapy.
