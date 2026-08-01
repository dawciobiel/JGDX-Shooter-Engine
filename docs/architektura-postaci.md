# Architektura Postaci (Hybrid Rendering System)

Dokument opisuje system tworzenia i konfiguracji postaci (gracza, przeciwników, NPC) w silniku
JGDX-Shooter. System ten opiera się na hybrydowym modelu renderowania, modularnym systemie AI oraz
ujednoliconych stanach animacji.

---

## 1. Koncepcja Hybrydowa

Silnik wspiera dwa tryby wizualizacji postaci w jednym pliku konfiguracyjnym:

1. **Proceduralny**: Rysowanie za pomocą prymitywów geometrycznych (`ShapeRenderer`).
2. **Sprite'owy**: Tradycyjny system oparty na teksturach i animacjach (TextureAtlas).

Każda encja definiuje oba zestawy właściwości (m.in. `primaryColor`, `radius` dla trybu
proceduralnego oraz `atlasPath`, `regionName` dla trybu sprite'owego), co pozwala na płynne
przełączanie trybu w `engine.toml` bez zmiany prefabów.

---

## 2. Modularny System AI

Postacie (ENEMY) wykorzystują system komponentów do definiowania zachowań (Traits):

* **DecisionComponent**: Przechowuje aktualne intencje jednostki (np. `wantsToShoot`).
* **TraitComponents**: (np. `ShootingTrait`, `MeleeTrait`) przechowują dane konfiguracyjne (zasięg, cooldowny, obrażenia).
* **DecisionSystem**: Główny system AI, który analizuje otoczenie i aktualizuje `DecisionComponent`.
* **CombatSystem**: Wykonawca akcji walki, który czyta intencje i obsługuje
  auto-przeładowanie. Obrażenia zadaje wprost, bez mnożnika — komponent `Attack`
  z polem `damageMultiplier` został usunięty 2026-08-01, a przestał być czytany
  już w maju, przy refaktoryzacji architektury broni i amunicji.

---

## 3. Stany Animacji

System animacji korzysta z ujednoliconych stanów w kodzie (Java) i konfigu (JSON):

| Kod (Java Enum) | Klucz w JSON | Opis |
| :--- | :--- | :--- |
| `IDLE` | `IDLE` | Stan spoczynku. |
| `MOVE` | `MOVE` | Poruszanie się. |
| `SHOOT` | `SHOOT` | Strzelanie (broń dystansowa). |
| `MELEE` | `MELEE` | Atak wręcz. |
| `HIT` | `HIT` | Reakcja na obrażenia. |
| `TAUNT` | `TAUNT` | Prowokacja / Celebracja po zabójstwie. |
| `DIE` | `DIE` | Śmierć (looping: false). |

---

## 4. Struktura Pliku Prefaba (`.json`)

```json
{
  "version": "1.0.0",
  "type": "ENEMY",
  "components": {
    "Name": { "name": "Spider robot" },
    "Renderer": { 
      "mode": "SPRITE", 
      "properties": { 
        "atlasPath": "...", "regionName": "idle",
        "width": 256, "height": 256, "rotationOffset": 90.0
      } 
    },
    "Animation": {
      "config": {
        "MOVE": { "type": "ATLAS", "path": "...", "region": "move", "frameDuration": 0.08, "looping": true }
      }
    }
  }
}
```
