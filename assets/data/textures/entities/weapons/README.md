# Folder: assets/data/textures/entities/weapons/

Ten katalog zawiera atlasy tekstur (`.atlas`) oraz powiązane pliki graficzne (`.png`) dla broni używanych przez jednostki (gracza oraz AI) w grze.

## Zastosowanie

Pliki z tego katalogu są ładowane przez `SpriteCharacterRenderer` w przypadku encji posiadających komponent `Renderer` ustawiony w tryb `SPRITE`.

## Standardy plików

- Każda broń powinna posiadać parę plików: `<nazwa_broni>.atlas` oraz `<nazwa_broni>.png`.
- Atlasy powinny definiować regiony (klatki animacji), takie jak `idle`, `shoot`, `reload`, używane przez `AnimationComponent`.
- Wszystkie grafiki w tym folderze odnoszą się do broni trzymanej "w rękach" przez postać, nie do przedmiotów leżących na ziemi (pickupów).

## Dodawanie nowej broni

Przy dodawaniu nowej broni w trybie `SPRITE`:

1. Umieść pliki atlasu i tekstury w tym folderze.
2. W konfiguracji broni (`WEAPON_.../config.json`) ustaw:

   ```json
   "Renderer": {
     "mode": "SPRITE",
     "properties": {
       "atlasPath": "data/textures/entities/weapons/<nazwa_broni>.atlas",
       "regionName": "idle"
     }
   }
   ```
