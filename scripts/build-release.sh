#!/usr/bin/env bash

set -euo pipefail

# Automatically locate JDK 21 in SDKMAN in case the default Java in PATH is a different version (e.g. 27)
SDKMAN_JAVA21=$(find "${SDKMAN_DIR:-$HOME/.sdkman}/candidates/java" -maxdepth 1 -mindepth 1 -name "21*" 2>/dev/null | sort -V | tail -n 1 || true)

if [[ -n "$SDKMAN_JAVA21" ]]; then
    export JAVA_HOME="$SDKMAN_JAVA21"
    export PATH="$JAVA_HOME/bin:$PATH"
fi

command -v java >/dev/null || {
    echo "java not found in PATH"
    exit 1
}

JAVA_VER=$(java -version 2>&1 | head -1 | grep -oE '"[0-9]+' | tr -d '"')
[[ "$JAVA_VER" -eq 21 ]] || {
    echo "Exactly Java 21 is required for jlink (packageWinX64), found: $JAVA_VER"
    exit 1
}

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$DIR"

# Determine release version from GitHub ref, local git tag, or fallback to short commit hash
if [[ "${GITHUB_REF_TYPE:-}" == "tag" && -n "${GITHUB_REF_NAME:-}" ]]; then
    RELEASE_VER="$GITHUB_REF_NAME"
else
    RELEASE_VER=$(git describe --tags --exact-match 2>/dev/null || git describe --tags --always 2>/dev/null || echo "dev")
fi
echo "Building release version: $RELEASE_VER"

# Clean old release archives and temporary repackaging directories (preserves cached JDKs in build/construo/jdk/)
echo "Cleaning old release packages..."
rm -rf build/construo/dist/* build/tmp/construo-repack-*

# Stop any running Gradle daemon that might be bound to a different Java version
./gradlew --stop >/dev/null 2>&1 || true

export GRADLE_OPTS="-XX:+UseZGC -Xms512m -Xmx2g"

./gradlew packageLinuxX64 packageWinX64 packageMacX64 packageMacM1

# Rename archives to include the release version and generate SHA-256 checksums
DIST_DIR="$DIR/build/construo/dist"
if [[ -d "$DIST_DIR" ]]; then
    (
        cd "$DIST_DIR"
        for f in JGDX-Shooter-Engine-*.zip; do
            [[ -e "$f" ]] || continue
            # Insert version before target suffix (e.g. JGDX-Shooter-Engine-linuxX64.zip -> JGDX-Shooter-Engine-v0.5.0-linuxX64.zip)
            NEW_NAME="${f/JGDX-Shooter-Engine-/JGDX-Shooter-Engine-${RELEASE_VER}-}"
            mv "$f" "$NEW_NAME"
        done

        echo "Generating SHA-256 checksums..."
        rm -f SHA256SUMS.txt
        sha256sum *.zip > SHA256SUMS.txt
        cat SHA256SUMS.txt
    )
fi

echo "Release build completed successfully. Artifacts are located in: $DIST_DIR"
