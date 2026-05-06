import json
import os
import tomllib
from pathlib import Path

def validate():
    with open("assets/data/configs/engine.toml", "rb") as f:
        config = tomllib.load(f)
    
    assets_root = config["data"]["paths"]["assetsRoot"]
    entities_root = config["data"]["paths"]["entities"]
    roles = config["data"]["entityRoles"]

    errors = 0
    print(f"--- Asset Validator v1.1 ---\n")

    entities_path = Path(assets_root) / entities_root
    for config_file in entities_path.rglob("config.json"):
        rel_path = config_file.relative_to(entities_path)
        role = "OBJECT"
        for r_name, r_dir in roles.items():
            if str(rel_path).startswith(r_dir):
                role = r_name
                break
        
        try:
            with open(config_file, 'r') as f:
                data = json.load(f)
            
            if "components" in data:
                for comp_name, comp_data in data["components"].items():
                    paths_to_check = []
                    if "Texture" in comp_data:
                        paths_to_check.append(comp_data["Texture"].get("assetPath"))
                    if "Animation" in comp_data:
                        for anim in comp_data["Animation"].get("config", {}).values():
                            paths_to_check.append(anim.get("path"))

                    for p in paths_to_check:
                        if p:
                            # Heuristic: check if path exists relative to entity folder
                            # We assume sprites are in 'sprites/' subfolder within the entity root
                            file_path = config_file.parent.parent / p
                            if not file_path.exists():
                                print(f"[ERROR] {config_file}: Asset '{p}' not found (expected at {file_path})")
                                errors += 1
                            elif os.path.getsize(file_path) == 0:
                                print(f"[ERROR] {config_file}: Asset '{p}' is empty!")
                                errors += 1
        except Exception as e:
            print(f"[ERROR] {config_file}: Failed to parse JSON: {e}")
            errors += 1

    print(f"\n--- Validation Finished. Found {errors} errors. ---")

if __name__ == "__main__":
    validate()
