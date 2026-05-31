#!/usr/bin/env fish

if test (count $argv) -eq 0
    echo "From PROJECT location usage: "
    echo ""
    echo "  build-atlas.fish <entity_directory>"
    echo ""
    echo "Example:"
    echo " build-atlas.fish   assets/entities/prefabs/PROJECTILE_object-name"
    exit 1
end

set ENTITY_DIR $argv[1]
set CP "tools/converters/gdx-textures/libgdx-atlas-generator/runnable-texturepacker.jar:tools/converters/gdx-textures/libgdx-atlas-generator/AtlasBuilder.java"

# Kompilacja klasy (opcjonalnie, jeśli nie jest w build/)
javac -cp "tools/converters/gdx-textures/libgdx-atlas-generator/runnable-texturepacker.jar" tools/converters/gdx-textures/libgdx-atlas-generator/AtlasBuilder.java

# Uruchomienie
java -cp ".:tools/converters/gdx-textures/libgdx-atlas-generator/runnable-texturepacker.jar:tools/converters/gdx-textures/libgdx-atlas-generator/" AtlasBuilder $ENTITY_DIR
