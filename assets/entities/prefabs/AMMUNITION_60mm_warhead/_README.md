# AMMUNITION_60mm_warhead (Paczka amunicji / Przedmiot)

To jest zasób (loot), który leży na ziemi i który gracz może podnieść.

## Cykl życia

- **Kiedy powstaje:** Może być umieszczony na mapie przez level designera lub wypaść z przeciwnika po jego śmierci (drop).
- **Co robi: Posiada komponent AmmoPickup. Po wejściu gracza w ten obiekt, zwiększa on stan amunicji danego typu w jego ekwipunku (InventoryComponent).
- **Widoczność:** Zazwyczaj ikona pudełka z amunicją leżąca na podłodze.
- **Żywotność:** Leży na mapie dopóki nie zostanie podniesiony.
