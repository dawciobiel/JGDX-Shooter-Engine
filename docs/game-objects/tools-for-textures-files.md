# Narzędzia służące do cięcia plikóœ graficznych na fragmenty

ImageMagick

Jeśli klatki są w siatce:

```shell
    magick spritesheet.png -crop 64x64 output_%03d.png
```

crop - rozmiar pojedynczej klatki podany w pikselach, np. 64x64

output_%03d - nazwa plików wyjściowych wraz z numeracją, np. output_000.png, output_001.png, itd.
