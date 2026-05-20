# Architektura Postaci (Hybrid Rendering System)

Dokument opisuje system tworzenia i konfiguracji postaci (gracza, przeciwników, NPC) w silniku JGDX-Shooter. System ten opiera się na hybrydowym modelu renderowania oraz modularnym systemie AI.

---

## 1. Koncepcja Hybrydowa

Silnik wspiera dwa tryby wizualizacji postaci:
1. **Proceduralny**: Rysowanie za pomocą prymitywów geometrycznych (`ShapeRenderer`).
2. **Sprite'owy**: Tradycyjny system oparty na teksturach i animacjach, wspierający spakowane arkusze sprajtów przez **TextureAtlas** i animację stanów (IDLE, WALK, itp.) przy użyciu komponentu `Animation`.

---

## 2. Modularny System AI

Postacie (ENEMY) wykorzystują system komponentów do definiowania zachowań (Traits):

*   **DecisionComponent**: Przechowuje aktualne intencje jednostki (np. `wantsToShoot`).
*   **TraitComponents**: (np. `ShootingTrait`, `MeleeTrait`) przechowują dane konfiguracyjne (zasięg, cooldowny).
*   **DecisionSystem**: Główny system AI, który analizuje otoczenie i aktualizuje `DecisionComponent`.
*   **CombatSystem**: Wykonawca akcji walki, który czyta intencje i obsługuje fizyczne oddanie strzału (sprawdzając cooldowny i amunicję).

---

## 3. Struktura Pliku Prefaba (`.json`)

Każda postać definiowana jest przez plik JSON (Prefab), który łączy komponenty wizualne, statystyki i komponenty AI.

```json
{
  "version": "1.0.0",
  "type": "ENEMY",
  "components": {
    "Name": { "name": "Soldier" },
    "Inventory": { 
      "startingWeapons": ["entities/prefabs/WEAPON_pistol/config.json"],
      "startingAmmo": { "9mm_regular": 50 }
    },
    "Decision": {
      "actions": [
        { "type": "SHOOT", "weight": 1.0, "minRange": 0, "maxRange": 400 }
      ]
    },
    "Renderer": { 
      "mode": "SPRITE", 
      "properties": { 
        "atlasPath": "entities/prefabs/ENEMY_soldier/sprites/soldier.atlas",
        "regionName": "idle"
      } 
    },
    "Animation": {
      "config": {
        "IDLE": { "type": "ATLAS", "path": "...", "region": "idle", "frameDuration": 0.1 }
      }
    }
  }
}
```

---

## 4. Przepływ pracy
1. **Definicja**: Stwórz/edytuj plik JSON w `assets/entities/prefabs/`.
2. **Rejestracja**: Każdy nowy komponent musi być zarejestrowany w `PrefabService`.
3. **Logika**: Systemy (np. `DecisionSystem`, `CombatSystem`) automatycznie przetworzą nowe komponenty.
