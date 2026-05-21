#!/usr/bin/env python3

from PIL import Image

sheet = Image.open("spritesheet.png")

frame_width = 64
frame_height = 64

cols = sheet.width // frame_width
rows = sheet.height // frame_height

i = 0
for y in range(rows):
    for x in range(cols):
        box = (
            x * frame_width,
            y * frame_height,
            (x + 1) * frame_width,
            (y + 1) * frame_height
        )
        frame = sheet.crop(box)
        frame.save(f"frame_{i:03}.png")
        i += 1
