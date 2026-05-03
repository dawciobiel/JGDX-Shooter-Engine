#!/usr/bin/env python3
import os
import sys
import argparse


def touch(path: str):
    """Tworzy pusty plik jeśli nie istnieje"""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if not os.path.exists(path):
        with open(path, "w", encoding="utf-8"):
            pass


def create_structure(name: str, variant: str, with_atlas: bool):
    base_path = os.path.join(name, variant)

    structure = [
        "config",
        "textures",
        "animations",
        "sfx",
        "particles",
        "scripts",
    ]

    # Tworzenie katalogów
    for folder in structure:
        os.makedirs(os.path.join(base_path, folder), exist_ok=True)

    # Pliki
    files = [
        f"{base_path}/config/config.json",
        f"{base_path}/textures/idle.png",
        f"{base_path}/textures/walk.png",
        f"{base_path}/textures/death.png",
        f"{base_path}/sfx/hit.wav",
        f"{base_path}/sfx/death.wav",
        f"{base_path}/sfx/idle.wav",
        f"{base_path}/particles/blood.json",
        f"{base_path}/scripts/ai_logic.lua",
    ]

    # Atlas opcjonalny
    if with_atlas:
        files.append(f"{base_path}/animations/{name}.atlas")

    # Tworzenie plików
    for file in files:
        touch(file)

    print(f"[OK] Utworzono strukturę: {base_path}")


def main():
    parser = argparse.ArgumentParser(
        description="Create game object directory structure"
    )
    parser.add_argument("name", help="Object name (e.g. enemy)")
    parser.add_argument("variant", help="Variant name (e.g. zombie)")
    parser.add_argument(
        "--with-atlas",
        action="store_true",
        help="Create animations/<NAME>.atlas file",
    )

    args = parser.parse_args()

    create_structure(args.name, args.variant, args.with_atlas)


if __name__ == "__main__":
    main()
