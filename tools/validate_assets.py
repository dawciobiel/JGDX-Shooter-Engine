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
    print(f"--- Asset Validator v1.2 (Strict Mode) ---\n")

    entities_path = Path(assets_root) / entities_root
    for config_file in entities_path.rglob("config.json"):
        try:
            with open(config_file, 'r') as f:
                data = json.load(f)
            
            if "components" in data:
                for comp_name, comp_data in data["components"].items():
                    # Check for canBeDestroyed in Health
                    if comp_name == "Health":
                        if "canBeDestroyed" not in comp_data:
                            print(f"[ERROR] {config_file}: Missing 'canBeDestroyed' in Health component")
                            errors += 1
        except Exception as e:
            print(f"[ERROR] {config_file}: Failed to parse JSON: {e}")
            errors += 1

    print(f"\n--- Validation Finished. Found {errors} errors. ---")

if __name__ == "__main__":
    validate()
