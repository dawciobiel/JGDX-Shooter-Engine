# Opis (ROZWIĄZANE)

Czasami po zabiciu ENEMY spider_robot który znajduje się przy ścianie brak jest wyświetlania animacji stanu DIE. Ewentualnie stan DIE jest wyświetlany ale potem wyświetlany jest inny stan mimo, że ta jednostka nie żyje.

## Rozwiązanie
Błąd wynikał z faktu, że `CombatSystem` nie sprawdzał flagi `isDead` i nadpisywał stan animacji na `MELEE` lub `SHOOT` nawet po śmierci jednostki, jeśli ta miała aktywne intencje ataku.

**Poprawki:**
1. W `CombatSystem` dodano warunek pomijający martwe jednostki.
2. W `DamageSystem` dodano usuwanie komponentu `IntentComponent` natychmiast po śmierci.
3. W `AnimationSystem` stan `DIE` otrzymał najwyższy priorytet, zapobiegając przerwaniu animacji zgonu.
