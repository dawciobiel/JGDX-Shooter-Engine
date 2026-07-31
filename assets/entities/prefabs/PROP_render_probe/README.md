# PROP_render_probe

Permanent fixture for exercising renderer mode selection and the fallback to procedural drawing.
It is the only prefab in the repository that declares a **complete set for both modes** in one
config, so switching a single setting changes which path it takes and nothing else.

It deliberately uses **no templates**: `base/prop_default.json` would add an `ObjectRenderer`, and the
probe would then be drawn twice — once through the primitive path and once through the
`CharacterRenderer` path this fixture exists to observe.

## What it declares

| Procedural | Sprite |
| --- | --- |
| `primaryColor` `#7C4DFF` (violet) | `atlasPath` `pickups/health_and_ammo.atlas` |
| `accentColor` `#FFEB3B` (yellow) | `regionName` `health-green` |
| `radius` 20, `isCircle` true | `width` 40, `height` 40 |
| `useWeaponGraphic` true | `rotationOffset` 0.0 |

Violet circle with a yellow direction blob means procedural. A green cross means sprite. No other
entity draws in those colours, so one screenshot answers which path ran.

## Cases to check

Settings live in `assets/data/configs/engine.toml`.

| `rendererMode` | `debug.forceRendererMode` | Atlas present | Expected |
| --- | --- | --- | --- |
| `SPRITE` | unset | yes | green cross (sprite) |
| `SPRITE` | unset | no — misspell `atlasPath` | violet circle + one WARN line |
| `PROCEDURAL` | unset | yes | violet circle; the atlas is simply unused |
| `PROCEDURAL` | unset | no | violet circle |
| `SPRITE` | `PROCEDURAL` | yes | violet circle — the debug switch outranks the global mode |
| `SPRITE` | `SPRTIE` (typo) | yes | `IllegalStateException`; an unknown mode is a config error, not missing content |

The fallback is not silent — it logs at WARN through `EngineLoggers.RENDER`:

```text
Sprite renderer unavailable (...), falling back to procedural. Properties: {...}
```

Note that `mode: "PROCEDURAL"` in this file has no effect while `engine.toml` sets a global
`rendererMode`; the global value wins. It is declared anyway so the probe still says what it would
ask for on its own, and so the file shows what a complete declaration looks like.

## Using it

Place it on a map like any other prefab, e.g. in a spawner or an object layer entry pointing at
`entities/prefabs/PROP_render_probe/config.json`. It has no collider, no health and no behaviour —
it only draws.

Covered by `CharacterRendererFactoryTest` (the mode and fallback rules) and
`RendererDeclarationFilesTest` (that this file keeps its complete both-mode declaration).
