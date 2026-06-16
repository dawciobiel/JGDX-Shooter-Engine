# Map Architecture v2 - Blueprint

Ten folder służy jako wzorzec (template) dla wszystkich nowych map w silniku JGDX Shooter Engine.

## Struktura plików

- `data/map.tmx`: Główny plik mapy wyeksportowany z Tiled Map Editor (format JSON). Zawiera tilemapę, warstwy i obiekty (spawny, triggery).
- `map.meta.json`: Konfiguracja specyficzna dla silnika (oświetlenie, dźwięk, logika rozgrywki).
- `preview.png`: Miniatura mapy dla menu wyboru. Rekomendowana rozdzielczość: od 256x256 do 512x512 px.
- `nav/`: Folder na wygenerowane dane nawigacyjne (np. NavMesh).
- `scripts/`: Miejsce na opcjonalne skrypty mapy (np. Lua lub specyficzne hooki).
- `local/`: Assety specyficzne dla tej mapy.
    - `textures/`: Unikalne tekstury lub nadpisania tekstur globalnych.
    - `audio/`: Dźwięki specyficzne dla mapy.
    - `tilesets/`: Pliki `.tsx` i grafiki tilesetów używane tylko na tej mapie.
- `build/`: Pliki generowane automatycznie (powinny być ignorowane przez system kontroli wersji).

## Zasada "Local vs Global"

Silnik gry podczas ładowania zasobów stosuje następującą priorytetyzację:
1. Sprawdź, czy zasób istnieje w `assets/maps/<map_name>/local/`.
2. Jeśli nie istnieje, pobierz zasób z `assets/global/`.

Pozwala to na łatwe tworzenie unikalnych detali bez modyfikowania wspólnej bazy assetów.
