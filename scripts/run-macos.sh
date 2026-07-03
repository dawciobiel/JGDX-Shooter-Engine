#!/usr/bin/env bash

set -euo pipefail

command -v java >/dev/null || {
  echo "java not found in PATH"
  exit 1
}
JAVA_VER=$(java -version 2>&1 | head -1 | grep -oE '"[0-9]+' | tr -d '"')
[[ "$JAVA_VER" -ge 21 ]] || {
  echo "Java 21+ required, found: $JAVA_VER"
  exit 1
}

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

cd "$DIR"

export JDK_JAVA_OPTIONS="-XX:+UseZGC -Xms512m -Xmx2g -XstartOnFirstThread"

exec java -jar build/libs/JGDX-Shooter-Engine.jar "$@"
