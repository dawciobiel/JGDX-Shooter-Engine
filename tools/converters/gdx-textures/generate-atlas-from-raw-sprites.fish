#!/usr/bin/env fish

set OBJECT_DIR assets/entities/prefabs/WEAPON_pistol/sprites

set SOURCE_DIR $OBJECT_DIR/sprites/raw
set OUTPUT_DIR $OBJECT_DIR/sprites
set ATLAS_NAME pistol

java -cp tools/converters/gdx-textures/runnable-texturepacker.jar \
com.badlogic.gdx.tools.texturepacker.TexturePacker \
"$SOURCE_DIR" \
"$OUTPUT_DIR" \
"$ATLAS_NAME"
