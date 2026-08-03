# Propozycja Rozwoju AI: Od Logiki Sztywnej do Skryptowanej

> **Zrealizowane 2026-08-03.** Ten dokument proponował przeniesienie logiki z `AISystem` do drzew
> behawioralnych. Migracja jest zakończona: każdy prefab wroga ma drzewo, `AISystem` został
> usunięty razem z `AIComponent.behavior`, a chodzenie po ścieżce A* przeniesiono do
> `FollowPathAction`. Aktualny stan opisuje [behavior-trees.md](behavior-trees.md); ten plik
> zostaje jako zapis intencji i uzasadnienia.

Obecnie logika AI w silniku (np. przełączanie między `WANDER` a `CHASE`) jest zakodowana
bezpośrednio w klasie `AISystem.java`. Choć wydajne, utrudnia to tworzenie zróżnicowanych zachowań
dla wielu typów jednostek bez nadmiernego rozbudowywania kodu źródłowego Javy.

Poniżej przedstawiono dwie główne drogi rozwoju architektury AI.

---

## 1. Drzewa Behawioralne (Behavior Trees - BT)

Jest to standard w nowoczesnych silnikach gier (Unreal, Unity), natywnie wspierany przez bibliotekę **LibGDX AI**.

### Jak to działa?

Zachowanie definiuje się w osobnym pliku tekstowym (np. `zombie.bt`), który silnik ładuje przy starcie jednostki. Drzewo składa się z węzłów decyzyjnych:

* **Selector**: Wykonuje pierwszą akcję, która "może się udać".
* **Sequence**: Wykonuje serię kroków po kolei.
* **Condition**: Sprawdza np. `isPlayerVisible?`.

### Przykład pliku `.bt`

```text
# Drzewo dla Rushera
selector
  sequence
    condition: isPlayerInRange(400)
    action: chase
  action: wander(speed: 30)
```

### Zalety

* **Czytelność**: Łatwo zrozumieć logikę nawet przy bardzo złożonych zachowaniach.
* **Natywne wsparcie**: Silnik już używa LibGDX AI, więc wdrożenie BT jest naturalnym krokiem.
* **Modularność**: Można tworzyć "paczki" zachowań (np. "patrol", "atak", "ucieczka") i łączyć je w różnych kombinacjach.

---

## 2. Skryptowanie (Lua)

Polega na osadzeniu interpretera języka Lua (np. LuaJ) wewnątrz silnika Javy.

### Jak to działa?

W pliku `config.json` jednostki dodajemy ścieżkę do skryptu: `"ai_script": "scripts/stalker.lua"`. Silnik co określony czas wywołuje funkcję `updateAI(entityId)` z tego pliku.

### Przykład skryptu Lua

```lua
function updateAI(me)
    local dist = getDistanceToPlayer(me)
    if dist < 400 then
        setBehavior(me, "CHASE")
        setSpeed(me, 220)
    else
        setBehavior(me, "WANDER")
        setSpeed(me, 30)
    end
end
```

### Zalety

* **Absolutna elastyczność**: Skryptem można kontrolować wszystko (nie tylko AI, ale i statystyki, efekty wizualne).
* **Szybka iteracja**: Zmiana w skrypcie nie wymaga restartu silnika (Hot-Reloading).

---

## Rekomendacja dla JGDX-Shooter

Zaleca się wdrożenie **Drzew Behawioralnych (Behavior Trees)** jako głównej metody sterowania AI, ponieważ:

1. Są mniej podatne na błędy programistyczne niż czyste skrypty.
2. Zapewniają lepszą wydajność przy dużej liczbie jednostek.
3. Pozwalają na łatwe wizualne debugowanie (można graficznie podejrzeć, który "liść" drzewa jest obecnie aktywny).

**Następne kroki:**

1. Stworzenie klasy `BehaviorTreeLoader`.
2. Zdefiniowanie podstawowych zadań (`Task`) dla LibGDX AI: `ChaseTask`, `WanderTask`, `ShootTask`.
3. Przeniesienie obecnej logiki z `AISystem` do tych zadań.
