# System dźwięku

Jak silnik odtwarza dźwięk, jakie problemy z tym wiążą się w praktyce i które są
już rozwiązane. Konwencje przygotowania plików (bezszwowe pętle, poziomy w LUFS,
licencje) opisuje [system-pogody.md](system-pogody.md#wymagania-techniczne-dla-plików)
i nie są tu powtarzane.

---

## 1. Elementy

| Element | Rola |
|---|---|
| `AudioService` | jedyne wyjście do libGDX-a; cache `ścieżka → Sound`, start/stop instancji, zmiana głośności działającej |
| `SoundSystem` | dźwięki encji: strzał, trafienie, śmierć, atak wręcz, przeładowanie, pusty magazynek, podniesienie przedmiotu, taunt, dźwięki ciągłe, pomruk bezczynności |
| `AmbientSoundSystem` | tło: soundscape mapy, ambient terenu, pętla pogody, muzyka mapy, wyzwalacze strefowe |
| `SoundComponent` | dźwięki **per encja**, mapa `akcja → SoundDefinition` |
| `WeaponComponent` | dźwięki **per broń**: `shootSound`, `reloadSound`, `emptySound`, `idleSound` |

Podział jest celowy, ale przebiega **wzdłuż encji, nie wzdłuż zdarzeń**: `SoundSystem`
odpowiada za to, co wydaje z siebie konkretna jednostka, `AmbientSoundSystem` za tło
mapy. Do niedawna pokrywało się to z podziałem „zdarzeniowe vs ciągłe", ale przestało:
pomruk bezczynności należy do jednostki, a nie odpala go żadne zdarzenie — `SoundSystem`
sam pyta, czy już czas (sekcja 4.2).

---

## 2. Rozwiązywanie ścieżek — najczęstsze źródło cichych błędów

**To najważniejsza sekcja tego dokumentu.** Silnik ma **cztery** różne reguły
rozwiązywania ścieżek do assetów i piąty przypadek, w którym nie rozwiązuje ich
wcale. Pomyłka nie kończy się wyjątkiem — resolver zwraca `null`, wołający
sprawdza `!= null` i idzie dalej, więc **dźwięku po prostu nie ma**.

| Reguła | Buduje | Używana przez |
|---|---|---|
| `resolvePath(v, _)` | `v`, potem `assets/v` — **drugi argument jest ignorowany** | soundscape mapy, pętla pogody, ambient terenu, muzyka mapy |
| `resolveByConfigKey(k, v)` | `assets/<kategoria z KEY_TO_CATEGORY>/v` | pola prefabów: `shootSound`, `reloadSound`, `iconPath`, … |
| `resolveAudioPath(f, kat, mapId)` | `assets/audio/<kat>/global/f` (lub `…/maps/<mapId>/f`) | globalne fallbacki: domyślny strzał, `pickup`, `explosion` |
| `resolveUIAsset(v)` | `assets/ui/v` | `default_icon` w `hud-layout.json` |
| **brak** | wartość używana **dosłownie** | `SoundDefinition.paths` — wprost do `Gdx.files.internal` |

Wnioski praktyczne:

- W `SoundComponent` ścieżki **muszą** zawierać prefiks `assets/`. To jedyne pola
  dźwiękowe bez resolvera.
- `resolvePath` ignoruje drugi argument, więc `resolvePath("water_loop.wav", "audio/ambience")`
  szuka `water_loop.wav` i `assets/water_loop.wav` — **nie** w `audio/ambience/`.
  Ścieżkę trzeba podać od korzenia assetów.
- `resolveAudioPath` przyjmuje w nazwie podścieżkę, bo katalogi globalne są
  wewnątrz dalej podzielone (`weapons/default/shoot.wav`).

Te reguły były już źródłem czterech osobnych usterek — dlatego pilnuje ich
`AssetReferenceConsistencyTest`, który odwzorowuje wszystkie cztery i porównuje
odwołania z plikami na dysku. Świadome braki wymienia jego lista `ACCEPTED_GAPS`;
wszystko poza nią psuje build.

---

## 3. Co gra dzisiaj

| Dźwięk | Źródło ścieżki | Stan |
|---|---|---|
| strzał | `SoundComponent` (`SHOOT`) **na pocisku**, `WeaponComponent.shootSound` jako fallback | działa; kolejno: deklaracja pocisku → ścieżka broni → `sfx/global/weapons/default/shoot.wav`. **Z wyjątkiem broni z `consumesAmmo: false`** — ostrze nie ma wylotu lufy, więc nie pożycza wystrzału |
| przeładowanie, pusty magazynek | `WeaponComponent`, domyślne ze szablonu | działa; z fallbackiem globalnym |
| dźwięk ciągły broni | `shootSound` + flaga `isSustained` | działa (miotacz ognia, działo błyskawic) |
| buczenie trzymanej broni | `WeaponComponent.idleSound` | działa |
| trafienie, śmierć | `SoundComponent` (`HIT`, `DEATH`), z wariantami | działa; **bez** fallbacku — bez komponentu nie gra nic |
| taunt | `SoundComponent` (`TAUNT`), **jawna lista per jednostka** | działa; wyzwalany serią zabójstw, nie każdym |
| atak wręcz (stworzenie) | `SoundComponent` (`MELEE`), zdarzenie `MeleeEvent` | działa; odpalany zamachem, nie trafieniem |
| machnięcie ostrzem (broń biała) | `SoundComponent` (`SHOOT`) **na pocisku ostrza** | działa; nóż i maczeta strzelają `PROJECTILE_*_blade`, więc idą zwykłą drogą wystrzału, nie przez `MELEE` |
| pomruk jednostki | `SoundComponent` (`IDLE`), **bez zdarzenia** | działa; planuje się sam, odstęp losowany |
| kroki | `SoundComponent` (`WALK`), **bez zdarzenia** | działa; odstęp skalowany prędkością. Deklaruje gracz (7 wariantów) i pająk (3) |
| podniesienie przedmiotu | `SoundComponent` (`PICKUP`) **na przedmiocie** | działa; bez globalnego fallbacku |
| wybuch | globalne `explosion.wav` | działa; wcześniej `handleDetonation` **nie był subskrybowany** |
| ambient terenu | zaszyty w `getAmbianceForTile` | **nieosiągalny** — `TiledGameMap.getTile()` zwraca `null`, więc `TerrainChangeEvent` nie leci |
| pogoda | `render.weather.audio` mapy | działa |
| muzyka mapy | `audio.backgroundMusic` | działa, zapętlona |
| soundscape mapy | `audio.soundscape` | działa (pętle + zdarzenia losowe) |

Akcja `SHOOT` jest deklarowana **na prefabie pocisku**, nie na strzelcu. To, jak brzmi strzał, jest
własnością tego, co wylatuje z lufy: dwie bronie na ten sam nabój dzielą jedno nagranie, choć żadna go
nie deklaruje, a ten sam nabój wystrzelony przez zombie brzmi jak ten nabój. Broń, która nie wypuszcza
pocisku — raycast albo łuk błyskawicy — nosi własny `WeaponComponent.shootSound`, i to samo pole zostaje
fallbackiem dla czegokolwiek, czego nie przeniesiono. Dlatego `MELEE` jest osobną akcją, a nie odmianą
`SHOOT`: atak bez broni należy do stworzenia, nie do broni, której ono nie ma.

Odczyt z **encji**, a nie z pola tekstowego, daje wystrzałowi cały format deklaracji: warianty,
`pitchVariation`, `maxConcurrent`. Pojedynczy `String` na `WeaponComponent` nie potrafiłby wyrazić
żadnej z tych rzeczy — a przy broni automatycznej to właśnie one decydują, czy seria brzmi jak seria,
czy jak jeden plik puszczony dwadzieścia razy.

`EMPTY_CLICK` **został z enuma usunięty**. Klik pustej broni jest własnością mechanizmu,
nie trzymającej go postaci, więc nie ma dla niego sensownego wariantu per encja — a broni
i tak nie da się go dać przez `SoundComponent`, bo **broń po podniesieniu przestaje być
encją**: `InventoryComponent.weapons` trzyma nagie obiekty `WeaponComponent`, a encja broni
leżącej na mapie jest usuwana przy podniesieniu. Dźwięk musi więc siedzieć na polu
`WeaponComponent.emptySound`, które przeżywa w ekwipunku.

Głośność każdego dźwięku to `waga × volume × sfxVolume × masterVolume`
(muzyka: `musicVolume × masterVolume`). Wagi żyją w **`assets/data/configs/audio.toml`**,
w sekcji `[data.weights]` — do 2026-07-30 były zaszyte w `SoundSystem`, co przy strojeniu
uchem oznaczało rekompilację na każdą próbę:

| Klucz | Wartość | Co to jest |
|---|---|---|
| `death`, `taunt`, `explosion` | `0.8` | śmierć, taunt, wybuch — najgłośniejsze i rzadkie |
| `melee` | `0.7` | atak wręcz |
| `hit`, `idle` | `0.6` | trafienie, pomruk jednostki |
| `pickup`, `reload` | `0.5` | podniesienie przedmiotu, przeładowanie |
| `shoot`, `walk`, `sustained` | `0.4` | strzał z własnym nagraniem, kroki, pętla miotacza |
| `shootDefault`, `empty` | `0.3` | strzał z globalnego fallbacku, pusta broń |
| `weaponIdle` | `0.2` | buczenie trzymanej broni |

Dwie pułapki przy dodawaniu klucza. Nazwa musi mieć **pole w `AudioConfig.WeightsConfig`**,
bo Jackson jest tu ustawiony na ignorowanie nieznanych właściwości i literówkę po prostu
wyrzuci. Klucz musi też być zadeklarowany w **`ConfigValidator.getAudioSpec()`**, bo
NightConfigowe `correct()` usuwa wszystko, czego specyfikacja nie zna, **zanim** Jackson to
zobaczy. W obu przypadkach dźwięk gra dalej domyślną wartością z Javy, a plik konfiguracyjny
wygląda, jakby o czymś decydował. `AudioConfigTest` sprawdza więc wszystkie trzy strony —
plik, model i specyfikację — plus zamrożoną tabelę wartości z czasów, gdy siedziały w kodzie.

`shootDefault` jest **niżej** niż `shoot`, czyli ta sama akcja jest cichsza, gdy broń nie ma
własnego nagrania. To zaszłość przeniesiona bez zmiany, żeby wyjęcie wag z Javy było naprawdę
bezgłośne; czy oba mają być równe, rozstrzyga się przy odsłuchu — i dopiero teraz da się o to
zapytać, bo obie liczby stoją obok siebie w jednym pliku.

Wagi są **wagami akcji** — mówią, ile dana akcja znaczy względem innych, i dobiera się je raz.
Korektę per encja robi się polem **`volume`** w deklaracji dźwięku (mnożnik, domyślnie `1`), i to jest
właściwe miejsce na odpowiedź „za cicho": zmiana w configu zamiast rekompilacji, bez wydawania zapasu
w samym nagraniu, którego nie da się odzyskać bez ponownego cięcia pliku. Wypadkowa jest **ograniczana
do 1** przed miksem gracza — libGDX ignoruje wyższe wartości i robi to bez ostrzeżenia, więc `volume: 4`
nie zgłosiłoby błędu, tylko przestałoby działać. Ograniczenie przed miksem, a nie po nim, jest celowe:
inaczej `sfxVolume` nie mógłby już ściszyć zbyt śmiałej deklaracji.

Atak wręcz stoi **powyżej** trafienia, choć znaczy mniej, bo samo nagranie jest cichsze:
znormalizowane szczytowo jak pozostałe, niesie mimo to o ~5 dB mniej energii niż `hit.wav`.
Wagi są dobierane słuchem względem siebie, nie z poziomów plików.

---

## 4. Problemy i sposoby ich rozwiązania

### 4.1 Powtarzalność — „efekt karabinu maszynowego"

Ten sam plik odtwarzany wielokrotnie pod rząd brzmi mechanicznie, a przy wielu
jednostkach jak jedno źródło w echu.

Standardowe rozwiązania, w kolejności skuteczności:

1. **Warianty** — kilka nagrań tej samej akcji, losowane przy każdym odtworzeniu,
   z zakazem powtórzenia poprzedniego. Tak działają kontenery losowe w FMOD i Wwise,
   węzeł `Random` w Unreal `SoundCue`, `AudioStreamRandomizer` w Godot i `rndwave`
   w starych skryptach Quake/Source. **Zaimplementowane** — `SoundDefinition.pick()`,
   deklarowane przez `paths` (patrz sekcja 5).
2. **Randomizacja wysokości** — ±5–10% przy każdym odtworzeniu. Najtańszy zabieg z całej
   listy i jedyny, który **działa nawet przy jednym nagraniu**, więc uzupełnia warianty,
   a nie konkuruje z nimi. **Zaimplementowane** — `pitchVariation` w deklaracji akcji
   (sekcja 5), przez `AudioService.playSound(path, volume, pitch)` na
   `Sound.play(volume, pitch, pan)`. Trzymać małe wartości: powyżej mniej więcej ±10%
   głos zaczyna brzmieć jak inne stworzenie.

W repozytorium leżą dwie różne rodziny nagrań zombie i **nie wolno ich mieszać**:
`zombie_1..24.wav` to krótkie, głośne krzyki na −12…−18 LUFS (z tej rodziny jest `hit.wav`),
a `zombienoise1..3.wav` to dłuższe, ciche pomruki na −40…−48 LUFS — i właśnie te trzy grają
dziś jako warianty `IDLE`. Uwaga na pomiar: pliki krótsze niż 400 ms pokazują w `ebur128`
−70 LUFS, co jest **odczytem „brak danych"**, a nie poziomem, bo EBU R128 potrzebuje bloku
400 ms. Tak wyglądają `zombie_24.wav` i `zombie_attack.wav`; takie pliki normalizuje się
szczytowo.

### 4.2 Kadencja — dlaczego `WALK` to nie kwestia prawdopodobieństwa

`MovementSystem` działa **co klatkę**, więc idąca jednostka zgłasza ruch 60 razy
na sekundę.

- Samo prawdopodobieństwo tego nie naprawia: przy `chance = 0.05` to nadal ~3 kroki
  na sekundę i **nieregularnie**, a kroki wymagają rytmu.
- Stały `minInterval` też nie: dawałby równe kroki **niezależnie od prędkości** jednostki,
  więc skradanie i sprint brzmiałyby identycznie.

Ten drugi zarzut długo blokował `WALK` — i został zdjęty jedną linijką. `isDue(now, rate)`
dzieli wylosowany odstęp przez **tempo**, czyli prędkość encji względem jej własnego
`baseSpeed`. Zadeklarowany odstęp znaczy więc „kadencja przy normalnej prędkości", a
przyspieszenie zagęszcza kroki samo z siebie. Bez nowego pola w konfiguracji i bez nowego
systemu: `WALK` jedzie na **dokładnie tym samym** mechanizmie co `IDLE`, z jednym warunkiem
więcej — „tylko gdy encja się rusza", z tym samym progiem prędkości, którego `AnimationSystem`
używa do wejścia w stan `MOVE`, żeby dźwięk i animacja zgadzały się co do tego, kiedy chodzenie
się skończyło.

Tempo jest **względne, nie absolutne**: shambler z `baseSpeed` 100 i runner z 220 mają obaj
brzmieć jak idący normalnie, kiedy idą normalnie. Jest też ograniczone do przedziału
`[0.25, 3]`, bo kopniak od wybuchu potrafi na klatkę wyrzucić prędkość daleko poza `baseSpeed`
i bez tego zamieniłby kroki w serię.

> **Pułapka, na którą trzeba uważać przy ustawianiu odstępu.** Zadeklarowany odstęp to kadencja
> **przy `baseSpeed`**, a nie ta, którą realnie usłyszysz. Wędrujące AI rusza się na **ułamku**
> swojej prędkości maksymalnej — pomierzone na pająku w grze: ~0,285 — więc `minInterval: 1.0`
> dawało jeden krok na **3,5 s** i brzmiało jak cisza. Liczbę w configu trzeba więc dobierać do
> **typowej** prędkości danej jednostki, nie do maksymalnej; przy pająku 0,30–0,40 daje ~1,1–1,4 s
> podczas wędrowania i 0,30–0,40 s w pogoni za graczem. Ograniczenie tempa od dołu do `0.25`
> dodatkowo spłaszcza to dla bardzo wolnych jednostek.

**Jak mierzyć, czy krok będzie słyszalny.** Nie po RMS i nie po szczycie — obie te miary zawiodły
tu po kolei. Decyduje **energia powyżej ~300 Hz**, bo tam ucho jest najczulsze, a bas wymaga
znacznie wyższego ciśnienia i małe głośniki często go nie oddają wcale. Pomiar: **moc** (`|X|²`,
nie amplituda — to był błąd pierwszego podejścia) w pasmie `>300 Hz`, porównana z krokiem gracza.
Nagranie `steps.wav` pająka miało **100% mocy poniżej 300 Hz** i było w pasmie słyszalnym ~100×
słabsze od kroku gracza, czyli nie do uratowania ani wzmocnieniem, ani korekcją — nie ma tam czego
podnosić. Kroki pająka pochodzą więc z `stomp_1.wav` i `walk_4.wav`, które mają tam realną treść,
i są przeskalowane do **1,3× słyszalności kroku gracza**.

Kadencja u gracza wyszła z tempa jego własnego nagrania (stąpnięcia co 0,51 s), a potem została
przyspieszona po odsłuchu do `0.34–0.42`. U pająka **tempo nagrania okazało się nieistotne** —
liczy się prędkość, z jaką jednostka realnie się rusza, dlatego `0.30–0.40` (patrz pułapka wyżej).

**Markery na animacji zostają lepszym rozwiązaniem docelowym** — wiążą dźwięk z tą samą
animacją, którą widzi gracz. Odłożone świadomie: obecne animacje są tymczasowe, więc kalibrowanie
pozycji markerów per encja byłoby pracą do wyrzucenia razem z nimi.

Dla **pomruku bezczynności** (`IDLE`) rozwiązaniem jest natomiast właśnie **losowany odstęp**,
bo tam żaden rytm nie jest potrzebny — wręcz przeciwnie, chodzi o brak rytmu.
`maxInterval` zamienia deklarację w powtarzającą się: przed każdym odtworzeniem losowany jest
czas oczekiwania z `[minInterval, maxInterval]`. **Zaimplementowane** — `SoundDefinition.isDue()`,
odpytywane przez `SoundSystem`.

Dlaczego nie samo `chance`: pomruk jest sprawdzany co klatkę, więc prawdopodobieństwo na klatkę
degeneruje się do „gra niemal natychmiast, ilekroć minie próg" — kadencja wychodzi **stała**
niezależnie od wartości. Nieregularność daje wyłącznie losowanie samego odstępu. Ten sam wzorzec
co `soundscape.randomEvents` w `AmbientSoundSystem`.

Dwa szczegóły, które łatwo przeoczyć:

- **Pierwsze sprawdzenie tylko losuje czas i milczy.** Inaczej jednostka pomrukuje w chwili
  pojawienia się, a grupa zespawnowana razem — zgodnym chórem.
- **Odpytywanie jest rzadsze niż klatka** (0,2 s). `EntityManager.getEntitiesWithComponents`
  alokuje listę przy każdym wywołaniu, więc przegląd 60 razy na sekundę alokowałby ją tylko po to,
  by 59 razy odpowiedzieć „jeszcze nie". Zaokrąglenie oczekiwania do 0,2 s jest niesłyszalne przy
  odstępach rzędu sekund.

Potrzebny jest **odstęp** skalowany prędkością. Wzorzec już w silniku istnieje —
`AmbientSoundSystem` odlicza `deltaTime` od wylosowanego `MathUtils.random(minInterval, maxInterval)`
dla `soundscape.randomEvents`.

Docelowo lepszym rozwiązaniem są **markery na animacji**: w grach kroki odpala
konkretna klatka cyklu chodzenia, więc kadencja wynika z tej samej animacji, którą
widać na ekranie, i nie trzeba zgadywać odstępu dla każdej prędkości.
`AnimationComponent` trzyma `frameDuration` i regiony, więc jest na czym to oprzeć.
Naturalnym rozszerzeniem jest zestaw kroków per powierzchnia — `TerrainChangeEvent`
i enum `Tile` już istnieją.

### 4.3 Natłok przy wielu jednostkach

Dwadzieścia zombie pomrukujących naraz to hałas. Trzeba tu rozróżnić **dwa
zakresy**, bo prowadzą do różnych implementacji:

- **per encja** — jedna jednostka nie ma pomrukiwać co klatkę. Rozwiązuje to odstęp,
  nie limit — dla `IDLE` losowany (4–11 s u zombie), dla akcji zdarzeniowych stały próg. **Zaimplementowane** — `minInterval` w deklaracji akcji, odliczany
  względem czasu `SoundSystem`; stan siedzi w komponencie, więc każda encja ma własny
  licznik. Używa go dziś `HIT` zombie (`0.12` s), bo pod ogniem automatycznym
  trafienia lecą co kilka klatek i ten sam pomruk zlewa się w buczenie.
- **globalnie** — nie więcej niż *N* wystąpień tej akcji w całej scenie naraz. To
  własność **akcji**, nie pojedynczej encji. **Zaimplementowane** — `maxConcurrent`,
  egzekwowane centralnie w `SoundSystem`, kluczowane parą **(akcja, lista ścieżek)**.
  Równość po zawartości listy sprawia, że wszystkie encje z jednego szablonu dzielą
  **jeden** budżet, a warianty tej samej akcji go dzielą, zamiast mnożyć. Inaczej
  dwadzieścia encji z limitem `2` dałoby czterdzieści dźwięków, a trzy warianty —
  potrojony limit.

Odpowiednikami są „playback limit" w Wwise, „Sound Concurrency" w Unreal i „max
instances" w FMOD. Te narzędzia mają też **regułę rozstrzygania** przy osiągnięciu
limitu (`Prevent New`, `Stop Oldest`, `Stop Quietest`) oraz **priorytet**, żeby
kroki nie zagłodziły dźwięku śmierci. U nas wystarcza prostszy podział: akcje
powtarzalne podlegają limitowi, znaczące (`DEATH`, `HIT`) nie.

Ta część — limit globalny — jest **jedynym nierozwiązanym punktem** z trzech pierwotnie
postawionych: wariantów, prawdopodobieństwa i limitu natłoku.

> **Jak to obejść bez callbacku.** `Sound` w libGDX-ie nie ma **ani callbacku
> zakończenia, ani gettera długości**. Ale callback nie jest potrzebny — wystarczy
> wiedzieć **z góry, kiedy dźwięk się skończy**, a to wynika z nagłówka WAV
> (`rozmiar chunku data / bajty na sekundę`). Wybrane rozwiązanie: `AudioService`
> czyta długość raz przy ładowaniu (`WavDuration`), a `SoundSystem` trzyma **listę
> czasów zakończenia** per budżet; przed sprawdzeniem limitu usuwa wpisy już minione,
> więc długość listy to liczba dźwięków, które właśnie grają.
>
> Odrzucone alternatywy: (a) globalny minimalny odstęp na akcję — tańszy, ale
> realizuje limit tylko przez przypadek: przy krótkich klipach tłumi za mocno, przy
> długich wcale; (b) deklarowanie długości w configu — ta liczba rozjedzie się
> z plikiem przy pierwszej wymianie nagrania i nikt tego nie zauważy.
>
> Zastrzeżenie: nagłówek daje długość tylko dla WAV. Klip, którego nie da się
> zmierzyć, zostaje **bez limitu** — zgadywanie długości albo zwalniałoby miejsce za
> wcześnie, albo trzymało je na zawsze. Dźwięki encji są w repo `.wav`, a MP3 to
> wyłącznie muzyka, której limit nie dotyczy.

### 4.4 Brak przestrzenności

W silniku **nie ma tłumienia z odległością ani panoramowania** — `pan` nie jest
używany, a zombie za ekranem słychać tak samo jak to obok gracza. W innych silnikach
problem „wielu źródeł naraz" rozwiązuje się **najpierw** przez odległość i budżet
głosów (Unity dzieli głosy na „real" i „virtual", nadwyżkę wirtualizując zamiast
ucinać), a dopiero potem przez limity.

Limit natłoku łata objaw; przestrzenność usuwa przyczynę. To osobne, większe
zadanie — ale przy planowaniu limitów warto o nim pamiętać, żeby nie budować
skomplikowanej maszynerii tam, gdzie wystarczy nie odtwarzać rzeczy odległych.

### 4.5 Wszystko dekodowane do RAM-u

`AudioService` ładuje każdy plik przez `Gdx.audio.newSound()`, czyli trzyma
zdekodowany PCM w pamięci; **nie ma ścieżki strumieniowanej** (`Music`). Minuta
mono 16-bit/44,1 kHz to ~5 MB, a sześć utworów w `audio/music/` to po zdekodowaniu
~141 MB. libGDX-owy `Sound` jest przewidziany na krótkie klipy.

Stąd zasada: **pętle tła trzymamy krótkie** (15–30 s wystarcza dla szumu), a długie
pliki są kandydatem na `Music`. Zadanie w `tasks.md`.

### 4.6 Preload kontra zacięcia

Plik niezaładowany wcześniej dekoduje się przy pierwszym odtworzeniu — **w trakcie
rozgrywki**, tym dłużej, im dłuższy plik. `PreloadService` wczytuje więc z góry
dźwięki mapy, prefabów, soundscape'u, pętli pogody i globalne fallbacki.

Pułapka: `AudioService` kluczuje cache **po rozwiązanej ścieżce**, więc preload musi
rozwiązywać ją **dokładnie tak samo** jak miejsce odtwarzania. Inna forma tworzy
drugi wpis w cache'u i plik dekoduje się w grze mimo „zrobionego" preloadu —
poprawka wygląda wtedy na działającą, nie robiąc nic.

---

### 4.7 Taunty — kiedy się należą

Taunt był najgorszym przypadkiem natłoku w silniku: `DamageSystem` publikował
`TauntEvent` przy **każdej** śmierci, bez żadnego warunku, więc podczas strzelania
zagłuszał wszystko inne. Decyduje o tym teraz `TauntSystem`, a warunki są **celowo
niesymetryczne**, bo częstotliwość obu kierunków jest zupełnie inna:

- **Gracz zabijający wrogów** — zdarza się bez przerwy, więc taunt po każdym
  zabójstwie jest szumem. Potrzebna jest **seria**: `tauntKillThreshold` zabójstw
  w oknie `tauntKillWindow` (domyślnie 4 w 2 s). Licznik **zeruje się po taunt'cie**,
  więc długa seria taunt'uje co N zabójstw, a nie przy każdym powyżej progu. Razem
  z dźwiękiem leci komunikat na HUD.
- **Wróg zabijający gracza** — zdarzenie jednorazowe, kończące rundę, więc taunt leci
  od razu. Bramkowanie go serią oznaczałoby, że nigdy nie zagra.

Progi są **osobne od `multiKillThreshold`**, mimo że oba używają tego samego wzorca
(licznik plus okno). W praktyce wartości multi-killa nastawia się skrajnie przy
testowaniu tamtej funkcji, co uciszyłoby taunty jako efekt uboczny.

Globalny wyłącznik siedzi w `game.json`, obok własnych progów taunta:

```json
"tauntsEnabled": true,
"tauntKillThreshold": 4,
"tauntKillWindow": 2.0
```

Wyłączenie wycisza taunty w obu kierunkach, niezależnie od tego, co deklarują encje.
To `game.json`, a nie `engine.toml`, bo jest to przełącznik tego samego rodzaju co
`enableHitFlash` i `enableCameraShake` — „wyłącz tę klasę informacji zwrotnej" — a nie
element infrastruktury silnika. Trzymanie go osobno od jego własnych progów byłoby
dodatkowo rozdzieleniem rzeczy, które konfiguruje się razem.

**Pliki są deklarowane jawną listą per jednostka**, w konwencji
`audio/entities/<kategoria>/<jednostka>/taunt/`. Zniknął skan katalogu
`audio/sfx/global/taunt/`, który był ostatnią ścieżką dźwiękową, jakiej nie mógł
sprawdzić test spójności — i który grał dla każdej encji, chcianej czy nie. Encja bez
zadeklarowanego `TAUNT` po prostu nie taunt'uje.

---

### 4.8 Jeden strzał, dwa odtworzenia — i dlaczego żaden test tego nie widział

Przez cały czas istnienia `CombatSystem` **każdy strzał w grze odtwarzał swoje nagranie dwa razy**.
`BulletFiredEvent` był publikowany w dwóch miejscach osiągalnych z jednego pociągnięcia spustu: w pętli
`update` i w `fireProjectile`, do którego prowadzi opublikowany chwilę wcześniej `ShootEvent` — a
`EventBus` jest **synchroniczny**, więc oba trafiały do `SoundSystem` w tej samej klatce. Bronie raycast
dublowały się inną drogą: `BulletFiredEvent` z pętli plus `RaycastEvent` publikowany dla wiązki.

Ten sam plik zagrany dwukrotnie w odstępie milisekund to nie głośniejszy strzał, tylko strzał i jego
własne echo — plus filtracja grzebieniowa, bo dwie kopie tego samego przebiegu interferują. Objawia się
to jako „dźwięk brzmi jakoś tanio", nigdy jako „coś gra dwa razy", i dlatego podnoszenie głośności nigdy
nie dawało oczekiwanego efektu.

**Dlaczego nie wyszło to w testach.** Każdy test na tej ścieżce sam publikował `BulletFiredEvent` i
liczył, co wróciło. To mierzy **obsługę** zdarzenia i nigdy nie mierzy tego, ile razy zdarzenie zostaje
wysłane. Błąd był w wywołującym, a testy stały po stronie odbiorcy. Jedyny sposób, żeby go zobaczyć, to
pociągnąć spust — czyli wywołać `CombatSystem.update` i policzyć wywołania `AudioService`. Stąd
`CombatSystemShotSoundTest` konstruuje oba systemy na jednej szynie i nie publikuje niczego samodzielnie.

Wniosek ogólniejszy niż dźwięk: **test, który sam wywołuje zdarzenie, nie jest w stanie wykryć podwójnej
publikacji.** Przy każdym zdarzeniu, które ma zachodzić dokładnie raz, potrzebny jest przynajmniej jeden
test wchodzący od strony sprawcy.

**Dwa pokrewne przypadki z tej samej rodziny**, znalezione przy okazji:

- **Miotacz ognia nie miał flagi `isSustained`**, choć i ta dokumentacja, i komentarz w `CombatSystem`
  twierdziły, że to on jest bronią z dźwiękiem ciągłym. Przy `fireRate 0.05` dawało to razem z
  podwojeniem **40 jednorazowych odtworzeń na sekundę**. Mechanizm był sprawny — flaga siedziała tylko na
  działie błyskawic.
- **`RaycastEvent` bez ścieżki dźwięku wpadał w globalny fallback.** Zdarzenie nie nosi strzelca, więc
  `SoundSystem` nie miał czego zapytać o `isSustained` i nie odróżniał „nic nie zadeklarowano" od
  „celowa cisza". Skutki: pętla działa błyskawic grała razem z domyślnym strzałem, a łańcuch błyskawicy
  publikuje po jednym zdarzeniu na każde ogniwo **wyłącznie dla wizualizacji** — każde z nich odpalało
  domyślny wystrzał. Od teraz brak ścieżki w `RaycastEvent` znaczy cisza.

---

## 5. Format deklaracji dźwięku

**Świadomie bez zgodności wstecz.** Zmienia się tu architektura systemu dźwięku, nie
sam zapis: akcja przestaje być pojedynczą ścieżką, a staje się definicją z wariantami,
prawdopodobieństwem i limitem natłoku. Utrzymywanie zgodności oznaczałoby więc
podtrzymywanie konfiguracji dla architektury, której już nie ma — nie ma tam czego
chronić. Zamiast uczyć kod przyjmowania dwóch kształtów naraz, format został zmieniony,
a pliki konfiguracyjne przepisane; silnik jest w fazie tworzenia, więc koszt przepisania
jest bliski zeru. Poprzedni kształt `soundPaths: { AKCJA: "plik.wav" }` **nie jest już
obsługiwany** i nie ma dla niego cichego fallbacku — mapowanie po prostu go nie rozpozna,
a schema go odrzuca.

Stan obecny — wszystkie pola zaimplementowane:

```json
"Sound": {
  "actions": {
    "HIT": {
      "paths": ["assets/audio/entities/enemies/zombie/hit.wav"],
      "pitchVariation": 0.08
    },
    "MELEE": {
      "paths": ["assets/audio/entities/enemies/zombie/attack.wav"],
      "pitchVariation": 0.1,
      "chance": 0.7
    },
    "IDLE": {
      "paths": [
        "assets/audio/entities/enemies/zombie/idle_1.wav",
        "assets/audio/entities/enemies/zombie/idle_2.wav",
        "assets/audio/entities/enemies/zombie/idle_3.wav"
      ],
      "pitchVariation": 0.12,
      "minInterval": 4.0,
      "maxInterval": 11.0,
      "maxConcurrent": 2
    }
  }
}
```

| Pole | Znaczenie | Domyślnie | Stan |
|---|---|---|---|
| `paths` | lista nagrań do wyboru; przy jednym nagraniu lista jednoelementowa | wymagane, min. 1 | **działa** |
| `pitchVariation` | rozrzut tempa odtwarzania jako część całości; `0.08` to ±8% | `0` | **działa** |
| `chance` | prawdopodobieństwo odtworzenia; `(0..1]` | `1.0` | **działa** |
| `minInterval` | minimalny odstęp między odtworzeniami tej akcji dla tej encji (s); przy `maxInterval` także dolna granica losowania | `0` | **działa** |
| `maxInterval` | górna granica losowanego odstępu; ustawienie czyni akcję **samoplanującą się** | `0` (akcja zdarzeniowa) | **działa** |
| — | *(nie jest polem konfiguracji)* tempo: przy `WALK` odstęp jest dzielony przez prędkość encji względem jej `baseSpeed`, z ograniczeniem do `[0.25, 3]` | — | **działa** |
| `maxConcurrent` | limit jednoczesnych wystąpień **w całej scenie**; budżet dzielony przez wszystkie encje z tą samą listą nagrań | `0` (bez limitu) | **działa** |
| `volume` | korekta głośności per encja, mnożnik wagi akcji; wypadkowa ograniczana do `1` | `1` | **działa** |

`paths` jest **listą także dla jednego pliku** — jeden sposób zapisu zamiast dwóch,
bez przypadku szczególnego w kodzie i w schemacie. Liczba mnoga jest przy tym
istotna: klucz `path` w liczbie pojedynczej należy już do konfiguracji animacji,
gdzie ścieżki **są** rozwiązywane względem korzenia assetów — wspólny klucz
oznaczałby, że jedna z tych dwóch reguł musi być zła.

Nazwa `chance` jest spójna z istniejącymi `enemyDropChance` i `healthDropChance`
w `GameplayConfig`.

Uwagi:

- **Wybór wariantu nigdy nie powtarza poprzedniego.** Czysta losowość powtarza na
  tyle często, że to słychać — czyli dokładnie to, czemu warianty mają zapobiegać.
  Stan „ostatnio zagrany" żyje w komponencie, a `PrefabEntityBuilder` buduje
  komponenty **osobno dla każdej encji**, więc jednostki nie dzielą historii.
- **Zerowe `pitchVariation` nie rusza odtwarzania.** Dzięki temu dopisanie samych
  `paths` nie zmienia niczego względem stanu wcześniejszego, a wysokość jest świadomą
  decyzją per akcja. Schema ogranicza wartość do `[0, 0.5]` i odrzuca literówkę w nazwie
  pola, więc `pitch` zamiast `pitchVariation` nie przejdzie po cichu.
- **Oba limity liczą się od dźwięku, który był słyszalny**, nie od próby. Odrzucona próba
  nie przesuwa `minInterval` — bo „najwyżej raz na N sekund" znaczy dla nastawiającego
  właśnie tyle. Dlatego jedna metoda `shouldPlay(now)` stosuje oba warunki i sama zapisuje
  czas: rozbicie na zapytanie plus osobne `markPlayed` znaczyłoby, że wołający, który
  zapomni drugiej połowy, po cichu wyłącza `minInterval`.
- **`chance` działa też przy akcjach samoplanujących się**, ale nie opóźnia — przy nieudanym
  rzucie kolejny odstęp jest losowany tak samo, więc pomruki się przerzedzają, a nie odsuwają.
  Ignorowanie tam `chance` zostawiłoby zadeklarowaną wartość bez efektu.
- `chance` niższe od `1.0` przy zdarzeniach jednorazowych i znaczących (`DEATH`)
  wygląda jak błąd, nie jak efekt — tam nie ruszać. Schema odrzuca `0`: wyciszenie akcji
  przez wpisanie zera zostawiłoby deklarację, która wygląda na czynną. Akcję się usuwa.
- Przy osiągnięciu limitu dźwięk **pomijamy**; wariantu „zastąp najstarszy" nie
  wprowadzamy, dopóki nie znajdzie się przypadek, który go wymaga (`stopInstance`
  w `AudioService` już istnieje, więc to będzie tania zmiana).
- **Limit natłoku sprawdzany jest przed bramkami kadencji**, nie po nich. `shouldPlay`
  zapisuje czas, a `isDue` losuje kolejny odstęp — gdyby wykonały się dla odtworzenia,
  które limit scenowy zaraz odrzuci, `minInterval` liczyłby się od dźwięku, którego
  nikt nie usłyszał. Praktyczny skutek: jednostka zablokowana tłokiem nie traci swojej
  kolejki i zagra, gdy tylko zwolni się miejsce.
- **Nieznana nazwa akcji wysadza cały prefab**: Jackson rzuca `InvalidFormatException`,
  `ConfigMapper` łapie wyjątek i zwraca `null`, więc encja traci także poprawnie
  zadeklarowane akcje, a w logu ląduje jedna linia `Mapping failed`. Dlatego
  [entity.schema.json](schemas/entity.schema.json) ogranicza teraz nazwy akcji enumem —
  literówka pada na walidacji, zanim dojdzie do runtime'u.
- **Literówka w nazwie pola nie kosztuje nic** — mapper ignoruje nieznane właściwości, więc
  `minIntervall` zostawia limit na wartości domyślnej. Schema tego nie złapie w szablonach:
  szablony są fragmentami bez `type` na najwyższym poziomie, więc `entity.schema.json` ich nie
  waliduje. Pilnuje ich `SoundDeclarationFilesTest`, który przechodzi wszystkie prefaby i
  szablony i porównuje zadeklarowane pola z rzeczywistymi polami `SoundDefinition`.

---

## 6. Konwencje i szablony

Dźwięki deklaruje się w warstwie szablonów, w katalogu
`assets/entities/templates/sounds/`, a nie w `visuals/` — te odpowiadają za
wizualia. Mieszkają tam dziś pięć szablonów. `zombie_base.json`, `player_base.json` i
`spider_base.json` deklarują komponent `Sound`, czyli dźwięki encji. Dwa pozostałe dotyczą broni i ich podział jest
celowy:

| Szablon | Zawiera | Kto dziedziczy |
|---|---|---|
| `weapon_base.json` | `Sound.actions.PICKUP` | **wszystkie 15** broni, ostrza też — podniesienie maczety to nadal podniesienie |
| `shooting_weapon_base.json` | `Weapon.emptySound`, `Weapon.reloadSound` | **13** broni strzelających; nóż i maczeta nie, bo broń bez magazynka nie może być pusta |

Różnica w kształcie nie jest przypadkowa: klik i przeładowanie to pola na
`WeaponComponent`, bo broń **po podniesieniu przestaje być encją**, a podniesienie idzie
przez `SoundComponent`, bo broń **leżąca na mapie encją jest**. `PrefabService`
scala szablony **polami**, nie całymi komponentami, więc szablon z dwoma polami
`Weapon` nie wymazuje pozostałych, a deklaracja w samym prefabie wygrywa nad
szablonem. Szablon dzielony przez wiele jednostek (np.
`sounds/zombie_base.json` dla siedmiu prefabów zombie) sprawia, że jedna zmiana
obejmuje wszystkie; różnicowanie pojedynczej jednostki to nadpisanie w jej
własnym prefabie.

Katalogi nagrań, nazewnictwo, wymagania techniczne plików i zasady licencji:
[system-pogody.md](system-pogody.md#konwencja-nazw-plików-dźwiękowych).
