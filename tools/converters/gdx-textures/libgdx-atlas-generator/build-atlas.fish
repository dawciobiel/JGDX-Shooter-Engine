#!/usr/bin/env fish

if test (count $argv) -eq 0
    echo "Usage: build-atlas.fish <entity_directory>"
    exit 1
end

set ENTITY_DIR $argv[1]
set CP "tools/converters/gdx-textures/runnable-texturepacker.jar:tools/converters/gdx-textures/libgdx-atlas-generator/AtlasBuilder.java"

# Kompilacja klasy (opcjonalnie, jeśli nie jest w build/)
javac -cp "tools/converters/gdx-textures/runnable-texturepacker.jar" tools/converters/gdx-textures/libgdx-atlas-generator/AtlasBuilder.java

# Uruchomienie
java -cp ".:tools/converters/gdx-textures/runnable-texturepacker.jar:tools/converters/gdx-textures/libgdx-atlas-generator/" pl.shooter.tools.AtlasBuilder $ENTITY_DIR
