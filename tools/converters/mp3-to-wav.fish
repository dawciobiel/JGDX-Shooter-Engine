#!/usr/bin/env fish

# -----------------------------------------------------------------------------
# Project: JGDX-Shooter-Engine
# Script:  mp3-to-wav.fish
#
# Description:
#   Converts .mp3 to LibGDX-compatible WAV (PCM 16-bit, 44.1kHz, mono).
#
# Author:    Dawid Bielecki "dawciobiel"
# GitHub:    https://github.com/dawciobiel/JGDX-Shooter-Engine
# License:   GNU GPL 3.0
# Date:      2026-06-15
# -----------------------------------------------------------------------------

set INPUT $argv[1]
set OUTPUT $argv[2]

test -z "$INPUT" -o -z "$OUTPUT" && begin
    echo "Usage: mp3-to-wav.fish <input.mp3> <output.wav>"
    exit 1
end

test -f "$INPUT" || begin
    echo "Error: Input file not found: $INPUT"
    exit 1
end

ffmpeg -i "$INPUT" -acodec pcm_s16le -ac 1 -ar 44100 "$OUTPUT" || exit 1
echo
echo "✓ Conversion completed: $OUTPUT"
