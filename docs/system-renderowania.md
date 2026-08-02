# Tryby renderowania encji

Dokument opisuje, **jak silnik wybiera tryb renderowania encji** i co się dzieje,
gdy wybranego trybu nie da się zrealizować. Dotyczy encji rysowanych przez
`CharacterRenderer`, czyli tych z komponentem `Renderer`.

> Encje z komponentem `ObjectRenderer` (props, triggery) idą osobną, prostszą
> ścieżką i tego dokumentu nie dotyczą.

---

## 1. Dwa tryby

| Tryb | Klasa | Skąd bierze wygląd |
| --- | --- | --- |
| `PROCEDURAL` | `ProceduralCharacterRenderer` | figury z `ShapeRenderer` — `primaryColor`, `radius`, `isCircle` |
| `SPRITE` | `SpriteCharacterRenderer` | region z atlasu — `atlasPath`, `regionName`, `width`, `height` |

Oba tryby mogą występować **jednocześnie na jednej mapie**.
`RenderSystem.renderHybridEntities` jest wołane dwa razy na klatkę — raz
w passie `ShapeRenderer`, raz w passie `SpriteBatch` — i rozdziela encje przez
`instanceof`. Mieszanie trybów nigdy nie było technicznym ograniczeniem.

---

## 2. Kolejność decydowania o trybie

Rozstrzyga `CharacterRendererFactory.resolveMode`:

```text
debug.forceRendererMode   (engine.toml, null = nie nadpisuj)
        ↓  wygrywa nad wszystkim
rendererMode              (engine.toml, globalny dla całego silnika)
        ↓  wygrywa nad deklaracją encji
Renderer.mode             (prefab/szablon) — brany tylko gdy globalny jest pusty
```

Praktyczna konsekwencja: `engine.toml` ustawia `rendererMode = "SPRITE"`, więc
**deklaracja `Renderer.mode` w encji jest dziś martwa**. Dotyczy to
`templates/base/weapon_procedural_base.json`, czyli miotacz ognia od zawsze
renderuje się jako sprite, choć prosi o tryb proceduralny.

Czy `mode` per encja ma jeszcze jakiekolwiek znaczenie, jest **otwartym
pytaniem** — pozycja w [tasks.md](tasks.md). `debug.forceRendererMode` zostaje
narzędziem debugowym i nie jest przedmiotem tej wątpliwości.

---

## 3. Cofanie do trybu proceduralnego

**Encja bez używalnej grafiki jest rysowana proceduralnie, a nie wywala gry.**

Nikt nie łapie wyjątku z `CharacterRendererFactory` — `PrefabEntityBuilder`
i `SaveService` wołają ją wprost — więc zanim to powstało, jeden prefab
wskazujący na nieistniejącą grafikę **ubijał aplikację** przy pierwszym
zespawnowaniu tej encji. Tak zginęła gra przy pierwszym machnięciu nożem:
`PROJECTILE_blade` miał tylko parametry proceduralne, a globalny
`rendererMode = "SPRITE"` je przesłaniał.

Cofnięcie obejmuje **wszystkie cztery** sposoby, w jakie sprite może się nie
udać — wszystkie są sprawdzane w konstruktorze `SpriteCharacterRenderer`, więc
wystarcza jedno `try` wokół niego:

- brak `atlasPath`,
- brak `regionName`,
- plik atlasu, którego `resolvePath` nie znajduje,
- `regionName`, którego nie ma w atlasie.

Dwa ostatnie są istotne: **podstawienie pustego atlasu nigdy nie było obejściem**
pierwszych dwóch — zmieniało tylko treść komunikatu awarii.

Cofnięcie **nie jest ciche** — leci ostrzeżenie przez `EngineLoggers.RENDER`:

```text
Sprite renderer unavailable (...), falling back to procedural. Properties: {...}
```

Poziom `WARN`, nie `ERROR`, świadomie: brak grafiki to na tym etapie projektu
stan oczekiwany, a encja nadal jest widoczna.

### Co nie jest cofane

Nieznana nazwa trybu (`"SPRTIE"`) **nadal rzuca wyjątek**. To literówka
w `engine.toml` albo w prefabie, czyli błąd konfiguracji, nie brak treści —
zgadywanie, który tryb miał być, ukryłoby ją za białym okręgiem.

---

## 4. Jak wygląda obiekt zastępczy

`ProceduralCharacterRenderer` podstawia własne wartości domyślne:
`primaryColor` → biały, `radius` → 16, `accentColor` → czerwony.

Dlatego **encja bez żadnych parametrów proceduralnych i tak jest widoczna** —
jako biały okrąg. Warto to zapamiętać, bo wcześniejsza notatka w `tasks.md`
twierdziła odwrotnie („domyślne zero i obiekt zniknie"); to było nieprawdziwe.

Deklarowanie `primaryColor` i `radius` służy więc **rozróżnialności**, nie
poprawności: gdy grafika jest niegotowa, ekran pełen jednakowych białych okręgów
nic nie mówi. Wartości ustawia się raz w szablonie kategorii, nie w każdym
prefabie:

| Szablon | Kolor zastępczy | Promień |
| --- | --- | --- |
| `base/weapon_default.json` | `#B0BEC5` szaroniebieski | 8 |
| `visuals/pickup_box.json` | `#FFC107` amber | 10 |

Pilnuje tego `RendererDeclarationFilesTest` — parytet „każdy renderer deklaruje
parametry proceduralne", po prefabach ze złożonymi szablonami. Test ma listę
`ACCEPTED_GAPS`, dziś pustą; wpis na nią ma być decyzją, nie sposobem na
zielony build.

---

## 4a. `primaryColor` barwi także sprite'y

Łatwo założyć — założyłem tak i się pomyliłem — że `primaryColor` dotyczy tylko
trybu proceduralnego, a encja rysowana z atlasu ignoruje kolor. **Nie ignoruje.**

`RenderSystem.getEntityTint` czyta `primaryColor` z `RendererComponent.properties`
i podaje go jako `tint` do renderera; `SpriteCharacterRenderer` robi z niego
`batch.setColor(tint)` przed narysowaniem klatki. Czyli kolor działa w obu
trybach, tylko **w trybie sprite jest barwieniem, nie kolorem docelowym**.

Dwie konsekwencje praktyczne:

- **Barwienie jest multiplikatywne.** Na ekranie widać iloczyn piksela atlasu
  i tintu, a nie zadeklarowany hex. Dlatego szukanie na zrzucie pikseli
  dokładnie w zadeklarowanym kolorze nie działa — brązowawy zombie przemnożony
  przez `#2196F3` daje przygaszony granat, nie `#2196F3`.
- **Czysta składowa gasi pozostałe kanały.** `#FF0000` zeruje zielony
  i niebieski, więc detal i cieniowanie atlasu przepadają i obiekt wychodzi
  płaski. Do odróżniania wariantów lepsza jest barwa z niezerowymi pozostałymi
  kanałami — `ENEMY_spider_robot_boss` używa `#FF5252` na tym samym atlasie co
  zwykły pająk i czyta się jako czerwony z jednego spojrzenia, zachowując rysunek.

To najtańszy sposób na wizualne rozróżnienie wariantów wroga dzielących atlas —
i warto o nim pamiętać, zanim ktoś zacznie robić drugi atlas tylko dla koloru.

Uwaga: tint z `primaryColor` przegrywa z dwiema rzeczami, które nadpisują go
wprost — błyskiem po trafieniu (`hitFlashTimer`, przeciążona biel) oraz
`ObjectRendererComponent.color`, sprawdzanym wcześniej.

---

## 5. Obiekt testowy

`assets/entities/prefabs/PROP_render_probe/` — jedyny prefab z **kompletem obu
trybów w jednym configu**, więc przełączenie jednego ustawienia zmienia ścieżkę
i nic więcej. Fiolet z żółtą kropką = proceduralny, zielony krzyż = sprite;
żadna inna encja nie rysuje się w tych barwach.

Tabela przypadków do sprawdzenia (globalny tryb, `forceRendererMode`, obecność
atlasu) jest w `README.md` obok prefabu.

---

## 6. Klasy i testy

| Element | Rola |
| --- | --- |
| `CharacterRendererFactory` | wybór trybu + cofanie do proceduralnego |
| `ProceduralCharacterRenderer` | rysowanie figurami, wartości domyślne obiektu zastępczego |
| `SpriteCharacterRenderer` | rysowanie regionem atlasu, walidacja w konstruktorze |
| `RenderSystem.renderHybridEntities` | dwa passy na klatkę, rozdział przez `instanceof` |
| `CharacterRendererFactoryTest` | reguły trybu i cofania (11 przypadków) |
| `RendererDeclarationFilesTest` | parytet deklaracji w prefabach i szablonach |
