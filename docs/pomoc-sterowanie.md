# Pomoc — skróty klawiszowe (overlay)

W grze dostępny jest przełączany overlay z legendą sterowania.

- **F1** — otwiera/zamyka pomoc.
- **ESC** — zamyka pomoc, gdy jest otwarta (poza pomocą ESC otwiera menu pauzy).
- Świat gry jest **wstrzymany**, dopóki pomoc jest otwarta (`engine.setPaused`, jak przy podsumowaniu mapy).

Overlay czyta **realne bindy** z konfiguracji (`assets/data/configs/input.toml` / `input.json`),
więc po zmianie klawisza legenda pokazuje aktualny — nic nie jest zaszyte na sztywno. Wygląd
(przyciemnienie tła) korzysta z `messageBackdrop` z `hud-layout.json`, tak jak podsumowanie mapy.

## Formatowanie legendy

- Dwie wyrównane kolumny: **KLAWISZ** (pogrubiony, żółty) i **AKCJA** (biały). Kolumny mają stałą
  szerokość (renderowane na stałych pozycjach X, nie przez dopełnianie spacjami — dzięki temu są
  wyrównane niezależnie od czcionki proporcjonalnej).
- Wiele klawiszy jednej akcji rozdzielonych `, ` (przecinek + spacja).
- Klawisze strzałek pokazywane jako arrowheady `˄ ˅ ˂ ˃` (glify z bundlowanego `.ttf`, więc
  identyczne na Windows/Linux/macOS — nie zależą od fontów systemowych).
- Legenda auto-skaluje się do wysokości/szerokości ekranu.

## Konfiguracja klawisza

```toml
# assets/data/configs/input.toml
helpKeys = [131]   # 131 = F1
```

Domyślnie **F1** (`InputConfig.helpKeys = {Input.Keys.F1}`).

## Architektura

- `GameAction.HELP` + `helpKeys` w `InputConfig`; bind w `InputMapper`.
- `InputMapper.getKeysFor(GameAction)` / `getMouseButtonsFor(GameAction)` — odczyt realnych bindów.
- `ControlsLegend` (engine) — formatuje kody klawiszy na nazwy (`Input.Keys.toString`, mysz → `LPM/PPM/ŚPM`).
- `PlayState` — przełącza overlay (F1 / ESC), pauzuje świat, buduje tekst legendy (polskie etykiety) i publikuje `HelpEvent`.
- `UISystem` — subskrybuje `HelpEvent`, rysuje wyśrodkowaną, auto-skalowaną (do wysokości ekranu) legendę na przyciemnionym tle.

Nowy efekt/akcję dodaje się tak jak inne: nowe `GameAction` + `*Keys` w `InputConfig`, a do legendy — wpis w `PlayState.buildHelpText`.
