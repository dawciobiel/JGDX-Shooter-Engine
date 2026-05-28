# Architektura Systemu Broni i Amunicji

Silnik wykorzystuje podejście komponentowe (ECS) do zarządzania uzbrojeniem. System został uproszczony, aby zapewnić wysoką wydajność i łatwość synchronizacji między systemem walki a interfejsem użytkownika (HUD).

---

# 1. Główne byty

## WEAPON
Definiowana przez `WeaponComponent` dołączony do encji (zazwyczaj Gracza lub AI).
Definiuje:
- szybkostrzelność (`fireRate`)
- czas przeładowania (`reloadTime`)
- tryb przeładowania (`autoReload`)
- rozrzut (`spread`)
- aktualny stan magazynka (`magazineAmmo`)
- rezerwę amunicji (`reserveAmmo`)
- powiązanie z pulą amunicji (`ammoId`)

## AMMUNITION (Inventory)
Amunicja jest zarządzana przez `InventoryComponent`. Nie tworzy ona osobnych encji, lecz jest przechowywana jako proste wartości liczbowe w mapie `ammoCounts`. Kluczem jest identyfikator folderu amunicji (np. `AMMUNITION_9mm_regular`).

## PROJECTILE
Fizyczny byt w świecie gry posiadający `ProjectileComponent`, prędkość oraz logikę zadawania obrażeń przy kolizji.

---

# 2. Model "Direct State"

W przeciwieństwie do poprzednich wersji, obecna architektura stawia na bezpośredni dostęp do danych:

## Przykładowy Prefab Broni
```json
{
  "type": "WEAPON",
  "components": {
    "Weapon": {
      "id": "projectile_glock",
      "name": "Glock 17",
      "ammoId": "AMMUNITION_9mm_regular",
      "fireRate": 1.3,
      "magazineSize": 15,
      "reloadTime": 1.5,
      "muzzleOffset": { "x": 35.0, "y": -10.0 }
    }
  }
}
```

---

# 3. Mechanizm Przeładowania

1. **Inicjalizacja**: Podczas ładowania mapy, `EntityFactory` wczytuje całkowitą ilość amunicji z konfiguracji mapy.
2. **Magazynek**: Broń jest automatycznie doładowywana do pełna (`magazineAmmo = magazineSize`).
3. **Rezerwa**: Pozostała amunicja trafia do pola `reserveAmmo` w `WeaponComponent` oraz do inwentarza.
4. **Przeładowanie**: `CombatSystem` pobiera pociski z `reserveAmmo` i uzupełnia `magazineAmmo`.

---

# 4. Dodawanie nowej broni
1. **Pocisk**: Dodaj prefab pocisku w `assets/entities/prefabs/PROJECTILE_.../`.
2. **Broń**: Dodaj prefab broni w `assets/entities/prefabs/WEAPON_.../`.
3. **Mapa**: Zarejestruj broń i całkowitą ilość amunicji w `startingEquipment` w `config.json` mapy.
