-- SQLite Schema Initialization
CREATE TABLE IF NOT EXISTS entities (
    id TEXT PRIMARY KEY,
    category TEXT NOT NULL,
    path TEXT NOT NULL,
    stats TEXT -- JSON string
);

CREATE TABLE IF NOT EXISTS items (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    hud_icon_path TEXT,
    entity_id TEXT,
    FOREIGN KEY(entity_id) REFERENCES entities(id)
);

CREATE TABLE IF NOT EXISTS weapon_ammo_links (
    weapon_id TEXT,
    ammo_id TEXT,
    PRIMARY KEY(weapon_id, ammo_id),
    FOREIGN KEY(weapon_id) REFERENCES entities(id),
    FOREIGN KEY(ammo_id) REFERENCES items(id)
);
