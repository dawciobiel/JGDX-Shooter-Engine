# Dokumentacja techniczna: Zestrzeliwanie pocisków (Interceptable Projectiles)

## Cel

Umożliwienie niszczenia pocisków typu "rakieta" w locie przez gracza i przeciwników.

## Wymagane zmiany architektoniczne

### 1. Rozszerzenie masek kolizji

Należy zaktualizować `EntityFactory`, aby pociski typu `ROCKET` posiadały maski uwzględniające przeciwne pociski:

- **Pocisk Gracza (PLAYER_PROJ)**: Maska musi zawierać `ENEMY_PROJ`.
- **Pocisk Wroga (ENEMY_PROJ)**: Maska musi zawierać `PLAYER_PROJ`.

### 2. Dodanie zdrowia do pocisków

Pociski typu `ROCKET` muszą zostać wyposażone w `HealthComponent` podczas procesu spawnowania w `EntityFactory`.

- **HealthComponent**: Wymagany do śledzenia HP rakiety.
- **Odporność**: Rakiety powinny posiadać określoną wartość HP, aby wymagały np. kilku trafień lub konkretnego typu broni do zniszczenia.

### 3. Logika obsługi zniszczenia (DamageSystem)

`DamageSystem` musi poprawnie obsługiwać `DamageRequest` dla encji typu `PROJECTILE`. Po otrzymaniu obrażeń, jeśli HP spadnie do zera, system musi:

1. Wyzyskać efekt wizualny wybuchu (VFX).
2. Usunąć encję pocisku ze świata.

## Uwagi

- Zmiana maski wpłynie na wydajność `CollisionSystem` poprzez zwiększenie liczby sprawdzanych par kolizji.
- Należy uważać na problem wzajemnego niszczenia się pocisków, jeśli mechanika ta zostanie rozszerzona na inne rodzaje amunicji niż rakiety.
