#!/usr/bin/env bash
set -euo pipefail

# Show memory consumption of the JVM usage launching JGDX-Shooter-Engine
# To launch it copy `assets` inside same directory where `.jar` package is. I.e. `build/libs`

cd ..
cd build/libs

/usr/bin/time -v java -jar JGDX-Shooter-Engine-1.0-SNAPSHOT-all.jar
