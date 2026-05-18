# Database Schema: JGDX Shooter Engine

This document defines the relational structure for the JGDX Shooter Engine's asset management. We are moving from a JSON-link-based system to an SQLite database to handle complex, many-to-many relationships.

## 1. ER Diagram (Conceptual)

```mermaid
erDiagram
    entities ||--o{ entity_stats : "has"
    entities ||--o{ items : "defines"
    items ||--o{ weapon_ammo_links : "ammo"
    entities ||--o{ weapon_ammo_links : "weapon"

    entities {
        string id PK
        string category
        string path
    }

    entity_stats {
        string entity_id FK
        string property_name
        string property_type
        string property_value
    }

    items {
        string id PK
        string name
        string hud_icon_path
        string entity_id FK
    }

    weapon_ammo_links {
        string weapon_id FK
        string ammo_id FK
    }
```

## 2. Core Tables

### `entities`
Stores physical world representations.
- `id` (TEXT, PK): Unique identifier.
- `category` (TEXT): Classification (e.g., `weapons`, `characters`, `projectiles`).
- `path` (TEXT): File system path to the entity root.

### `entity_stats` (EAV Pattern)
Stores flexible entity properties.
- `entity_id` (TEXT, FK): Identifier of the entity.
- `property_name` (TEXT): Property key (e.g., `damage`, `hp`).
- `property_type` (TEXT): Data type (e.g., `int`, `float`, `string`).
- `property_value` (TEXT): The actual value.

### `items`
Stores UI/Inventory representations.
- `id` (TEXT, PK): Unique identifier.
- `name` (TEXT): Display name.
- `hud_icon_path` (TEXT): Path to the HUD icon.
- `entity_id` (TEXT, FK): Link to the physical entity.

### `weapon_ammo_links`
Defines which weapons can use which types of ammunition.
- `weapon_id` (TEXT, FK)
- `ammo_id` (TEXT, FK)

## 3. Migration Workflow
1. **Source of Truth**: Database is the source of truth for relationships and stats. Files are for binary assets only.
2. **Import Process**: On build or startup, an import tool parses definitions into the SQLite database.
3. **Engine Runtime**: The engine queries the database to resolve relationships.
