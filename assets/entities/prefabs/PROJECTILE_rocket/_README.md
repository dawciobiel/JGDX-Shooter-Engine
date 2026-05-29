# PROJECTILE_rocket (Pocisk w locie)

Obiekt poruszający się po mapie, który zadaje obrażenia po trafieniu w cel.

## Cykl życia

- **Kiedy powstaje:** W momencie naciśnięcia spustu przez gracza lub przeciwnika.
- **Co robi: Posiada komponenty Velocity (prędkość), Collider (wykrywanie trafień) oraz Projectile (logika lotu i obrażeń).
- **Widoczność:** To jest ta "żółta kropka" lub smuga, którą widzisz lecącą w stronę przeciwnika.
- **Żywotność:** Krótka. Znika (jest usuwany z mapy) po trafieniu w cel lub ścianę, albo po upływie czasu życia (lifetime).

## Pararametry

Prędkość pocisku jest zdefiniowana w dwóch miejscach w pliku konfiguracyjnym `config.json`, które powinny być ze sobą spójne:

   1. `components.Projectile.speed`: Ta wartość jest używana przez logikę systemu pocisków.
   2. `components.Velocity.baseSpeed`: Ta wartość jest używana przez system fizyki/ruchu do inicjalizacji wektora prędkości.

Obie wartości powinny być takie same, aby uniknąć nieścisłości w działaniu systemów ECS (np. jeśli jeden system nadpisuje dane drugiego podczas inicjalizacji).
