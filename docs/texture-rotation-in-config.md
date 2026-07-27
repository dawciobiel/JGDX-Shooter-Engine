# Rotacja tekstur w konfiguracji

W silniku LibGDX (oraz w większości systemów matematycznych używanych w grach 2D), kąty liczone są przeciwnie do ruchu wskazówek zegara, zaczynając od osi dodatniej X.

Oto jak rozkładają się kierunki:

| Kąt  | Kierunek         | Opis                             |
|------|------------------|----------------------------------|
| 0°   | W prawo (Wschód) | Punkt startowy (dodatnia oś X). |
| 90°  | W górę (Północ)  | Dodatnia oś Y.                  |
| 180° | W lewo (Zachód)  | Ujemna oś X.                    |
| 270° | W dół (Południe) | Ujemna oś Y.                    |
| -90° | W dół (Południe) | To samo co 270°.                |

## Jak to wpływa na `rotationOffset`?

Jeśli grafika w pliku PNG jest narysowana tak, że lufa broni lub twarz postaci patrzy:

- **W górę**: Musisz ustawić `rotationOffset = -90` (lub `270`), aby obrócić ją o 90 stopni zgodnie z ruchem wskazówek zegara do pozycji „w prawo”.
- **W lewo**: Musisz ustawić `rotationOffset = 180`, aby ją odwrócić.
- **W dół**: Musisz ustawić `rotationOffset = 90`, aby obrócić ją „do góry” w stronę osi `0°`.

## Podsumowanie

`rotationOffset` to wartość, którą silnik dodaje do aktualnego kąta poruszania się encji, aby
„wyprostować” grafikę tak, by jej wizualny przód pokrywał się z logicznym kierunkiem ruchu (którym
dla `0°` jest prawo).

## Szybka ściągawka

Jeśli sprite patrzy w:

- **Górę** → `rotationOffset = -90`, czyli w configu trzeba wstawić `90`
- **Dół** → `rotationOffset = 90`, czyli w configu wstawić `-90`
- **Lewo** → `rotationOffset = 180`, czyli w configu wstawić `-180`
- **Prawo** → `rotationOffset = 0` (idealnie)
