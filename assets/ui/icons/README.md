# Folder: assets/ui/icons/

Ten katalog zawiera zasoby graficzne używane przez interfejs użytkownika (HUD) gry.

## Zastosowanie

Pliki z tego katalogu są używane do wyświetlania ikon przedmiotów, broni i innych elementów interfejsu (np. w oknie ekwipunku lub na pasku szybkiego wyboru).

## Struktura plików

- Ikony broni: `.png` (raster) – zalecany format dla ikon HUD.
- Podkatalog `army-style-png/`: Zawiera specyficzne style ikon (atlasy `.atlas` + tekstury `.png`) używane w grze.

## Dodawanie nowej ikony broni

Aby dodać ikonę dla nowej broni (np. miotacza płomieni):

1. Przygotuj grafikę ikony w formacie `.png` (zalecane przezroczyste tło, rozmiar potęgi dwójki, np. 128x128).
2. Umieść plik w `assets/ui/icons/` lub odpowiednim podkatalogu.
3. W konfiguracji broni (`WEAPON_.../config.json`) zaktualizuj pole `iconPath`:

   ```json
   "Weapon": {
     "iconPath": "flamethrower.png"
   }
   ```

   *(Uwaga: Silnik automatycznie załaduje ikonę, jeśli ścieżka jest poprawna w odniesieniu do zasobów UI).*
