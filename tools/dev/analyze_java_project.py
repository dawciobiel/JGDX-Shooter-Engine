#!/usr/bin/env python3

import os
import re
from pathlib import Path

BASE_DIR = Path("src/main/java")

java_files = []
total_lines = 0
code_lines = 0

file_line_counts = []

# Regexy do filtracji
empty_line = re.compile(r'^\s*$')
single_comment = re.compile(r'^\s*//')
multi_comment_start = re.compile(r'/\*')
multi_comment_end = re.compile(r'\*/')

for file in BASE_DIR.rglob("*.java"):
    java_files.append(file)

    with open(file, "r", encoding="utf-8", errors="ignore") as f:
        lines = f.readlines()

    line_count = len(lines)
    total_lines += line_count
    file_line_counts.append((file, line_count))

    in_multiline_comment = False

    for line in lines:
        stripped = line.strip()

        if in_multiline_comment:
            if multi_comment_end.search(stripped):
                in_multiline_comment = False
            continue

        if empty_line.match(stripped):
            continue

        if single_comment.match(stripped):
            continue

        if multi_comment_start.search(stripped):
            if not multi_comment_end.search(stripped):
                in_multiline_comment = True
            continue

        code_lines += 1


# ===== Wyniki =====

file_count = len(java_files)
avg_lines = total_lines / file_count if file_count else 0

print("=== JAVA PROJECT ANALYSIS ===")
print(f"Katalog: {BASE_DIR}")
print()

print(f"Liczba plików .java: {file_count}")
print(f"Łączna liczba linii: {total_lines}")
print(f"Linie kodu (bez pustych i komentarzy): {code_lines}")
print(f"Średnia liczba linii na plik: {avg_lines:.2f}")

print("\n=== TOP 10 NAJWIĘKSZYCH PLIKÓW ===")
for file, count in sorted(file_line_counts, key=lambda x: x[1], reverse=True)[:10]:
    print(f"{count:6}  {file}")
