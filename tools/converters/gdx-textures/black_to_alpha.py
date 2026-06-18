#!/usr/bin/env python3
"""
================================================================================
SCRIPT:       black_to_alpha.py
DESCRIPTION:  Automatically converts black or near-black backgrounds to 
              transparent alpha channels in PNG images.
PROJECT:      JGDX-Shooter-Engine
GITHUB:       https://github.com/dawciobiel/JGDX-Shooter-Engine
AUTHOR:       Dawid Bielecki (dawciobiel)
DATE:         2026-06-18
LICENSE:      GNU GPL v3

JGDX-Shooter-Engine
Copyright (C) 2026 Dawid Bielecki (dawciobiel)

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program.  If not, see <https://www.gnu.org/licenses/>.
================================================================================

USAGE:
    python black_to_alpha.py <pattern> [threshold]

PARAMETERS:
    <pattern>   A file path or glob pattern (in quotes) to match PNG files.
                Example: "assets/sprites/raw/*.png"
    
    [threshold] (Optional) An integer from 0 to 255. 
                Piksel is considered "black" if R, G, and B are all <= threshold.
                Default is 20. Use higher values for noisy backgrounds.

BEHAVIOR:
    The script preserves the original RGB values of the "erased" pixels while
    setting their Alpha to 0. This prevents "dark fringe" artifacts during
    texture filtering and scaling in the game engine.
================================================================================
"""
from PIL import Image
import glob
import os
import sys

def remove_black_background(input_path, threshold=20):
    """
    Converts black (or near-black) pixels to transparent in a PNG image.
    """
    try:
        img = Image.open(input_path).convert("RGBA")
        pixdata = img.load()

        width, height = img.size
        changed = False
        for y in range(height):
            for x in range(width):
                r, g, b, a = pixdata[x, y]
                # Check if color is below the threshold (near black)
                if r <= threshold and g <= threshold and b <= threshold:
                    # Set alpha to 0 but keep RGB to prevent bleeding artifacts
                    pixdata[x, y] = (r, g, b, 0)
                    changed = True

        if changed:
            img.save(input_path, "PNG")
            print(f"  [FIXED] {input_path}")
        else:
            print(f"  [SKIP]  {input_path} (no dark pixels found)")
            
    except Exception as e:
        print(f"  [ERROR] Could not process {input_path}: {e}")

if __name__ == "__main__":
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(1)

    pattern = sys.argv[1]
    limit = int(sys.argv[2]) if len(sys.argv) > 2 else 20

    files = glob.glob(pattern)
    if not files:
        print(f"No files found matching pattern: {pattern}")
    else:
        print(f"Processing {len(files)} files with threshold {limit}...")
        for f in files:
            remove_black_background(f, limit)
        print("Done.")
