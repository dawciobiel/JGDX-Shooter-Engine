To jest klasyczny problem rozdzielenia: **weapon logic / ammo definition / projectile behavior**. Najważniejsze: nie łącz tego przez dziedziczenie, tylko przez **kompozycję + „typy kompatybilności” (tags / constraints)**.

---

# 1. Rozdziel trzy byty (to klucz)

## WEAPON

* źródło strzału
* kontroluje:

  * fire rate
  * recoil
  * input
* NIE definiuje pocisku bezpośrednio

## AMMUNITION (definicja „ładunku”)

* mówi *co ma powstać*
* np. „explosive_grenade_ammo”

## PROJECTILE

* runtime entity
* fizyka + kolizje + efekt końcowy

---

# 2. Problem który rozwiązujesz

Musisz obsłużyć:

### ✔ wiele weapon → wiele ammo

### ✔ ammo → wiele projectile types

### ✔ kompatybilność (nie wszystko pasuje do wszystkiego)

---

# 3. Najlepszy model: "Weapon → AmmoType → ProjectileType"

## WARSTWA 1: Weapon

```json id="wep1"
{
  "id": "rifle",
  "allowedAmmo": ["rifle_standard", "rifle_incendiary"]
}
```

---

## WARSTWA 2: Ammo (definicja strzału)

```json id="ammo1"
{
  "id": "rifle_incendiary",
  "projectile": "bullet_fire",
  "damage": 10,
  "tags": ["fire", "light"]
}
```

---

## WARSTWA 3: Projectile (runtime behavior)

```json id="proj1"
{
  "id": "bullet_fire",
  "speed": 40,
  "lifetime": 2,
  "onHit": "burn_effect",
  "explosionRadius": 0
}
```

---

# 4. Kompatybilność (najważniejszy mechanizm)

Zamiast twardych klas:

## TAG SYSTEM

### Weapon ma whitelist:

```text id="tag1"
allowedAmmoTags: ["bullet", "explosive_light"]
```

### Ammo ma tag:

```text id="tag2"
tags: ["bullet", "incendiary"]
```

### Sprawdzenie:

```java id="logic1"
if (weapon.allowedTags intersects ammo.tags) → OK
```

---

# 5. Przykład Twojego przypadku

## Rifle

* strzela:

  * standard bullet
  * incendiary bullet

## Grenade launcher

* strzela:

  * explosive grenade

## Rocket launcher

* strzela:

  * heavy rocket

---

### Ammo mapping

```json id="map1"
rifle_standard → bullet_normal
rifle_incendiary → bullet_fire

grenade_heavy → grenade_explosive

rocket_heavy → rocket_explosive_big
```

---

# 6. Dlaczego to działa

✔ Weapon nie zna projectile
✔ Projectile nie zna weapon
✔ Ammo jest „mostem”

➡️ pełna separacja odpowiedzialności

---

# 7. Alternatywa (bardziej ECS-owa)

Zamiast AMMO jako byt:

### Weapon ma listę "fire modes"

```json id="ecs1"
{
  "weapon": "rifle",
  "modes": [
    {
      "trigger": "primary",
      "projectile": "bullet_normal"
    },
    {
      "trigger": "alt",
      "projectile": "bullet_fire"
    }
  ]
}
```

➡️ jeszcze prostsze w runtime

---

# 8. Najczęstszy błąd (którego unikaj)

❌ „Weapon tworzy Bullet class”

❌ „RocketLauncher extends Weapon”

❌ „if weapon == rocket → spawn RocketProjectile”

➡️ to zabija rozszerzalność

---

# 9. Dodatkowy upgrade (bardzo przydatny)

## Projectile + Modifiers

```json id="mod1"
{
  "base": "bullet",
  "modifiers": [
    "incendiary",
    "explosive",
    "piercing"
  ]
}
```

➡️ wtedy:

* jedna baza
* wiele efektów

---

# 10. Minimalny stabilny model (polecany)

Jeśli chcesz prostoty:

### WEAPON

* fire modes

### FIRE MODE

* wskazuje projectile

### PROJECTILE

* zachowanie

---

# 11. Wniosek

Najlepsze rozwiązanie dla Twojego przypadku:

➡️ **Weapon → Ammo (lub FireMode) → Projectile**
➡️ plus **tag-based compatibility**

