package pl.shooter.engine.world;

import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityRole;
import java.util.ArrayList;
import java.util.List;

/**
 * Modern loader for Tiled-based maps (expects .tmx / XML).
 */
public class TiledMapLoader implements MapLoader {
    private final ConfigService configService;
    private final EntityFactory entityFactory;

    public TiledMapLoader(ConfigService configService, EntityFactory entityFactory) {
        this.configService = configService;
        this.entityFactory = entityFactory;
    }

    @Override
    public MapData load(String mapFolderPath) {
        String dataPath = mapFolderPath + "/data";
        String mapFilePath = dataPath + "/map.tmx";
        
        MapData data = new MapData();
        
        // 1. Load Tiled Map
        data.tiledMap = new TmxMapLoader(new InternalFileHandleResolver()).load(mapFilePath);
        
        // 2. Load Meta (config.json)
        data.metadata = configService.loadAssetConfig(dataPath + "/config.json", MapMetadata.class);
        
        // 3. Extract entities from Tiled Object Layer
        List<MapConfig.EntityEntry> entities = new ArrayList<>();
        com.badlogic.gdx.maps.MapLayer entityLayer = data.tiledMap.getLayers().get("entities");
        if (entityLayer != null) {
            for (com.badlogic.gdx.maps.MapObject object : entityLayer.getObjects()) {
                if (object instanceof com.badlogic.gdx.maps.objects.RectangleMapObject rect) {
                    com.badlogic.gdx.maps.MapProperties props = object.getProperties();
                    
                    MapConfig.EntityEntry entry = new MapConfig.EntityEntry();
                    entry.x = rect.getRectangle().x;
                    entry.y = rect.getRectangle().y;
                    entry.width = rect.getRectangle().width;
                    entry.height = rect.getRectangle().height;
                    
                    Object roleObj = props.get("role");
                    entry.role = roleObj != null ? roleObj.toString() : null;
                    
                    Object prefabObj = props.get("prefab");
                    entry.prefabPath = prefabObj != null ? prefabObj.toString() : null;

                    // Copy all properties
                    java.util.Iterator<String> keys = props.getKeys();
                    while (keys.hasNext()) {
                        String key = keys.next();
                        entry.properties.put(key, props.get(key));
                    }

                    // 'comp.<Component>.<field>' properties become per-instance component overrides.
                    entry.componentOverrides = ComponentOverrideParser.parse(entry.properties);
                    if (!entry.componentOverrides.isEmpty()) {
                        pl.shooter.engine.logging.EngineLoggers.ENGINE.debug(
                                "Map object '{}' overrides components {}", object.getName(), entry.componentOverrides.keySet());
                    }

                    entities.add(entry);
                }
            }
        }
        
        data.entities = entities;
        return data;
    }

    @Override
    public void spawnEntities(MapConfig config) {
        if (config.entities == null) return;

        for (MapConfig.EntityEntry entry : config.entities) {
            String roleStr = entry.role != null ? entry.role.toUpperCase() : "OBJECT";
            EntityRole role;
            try {
                role = EntityRole.valueOf(roleStr);
            } catch (IllegalArgumentException e) {
                role = EntityRole.OBJECT;
            }

            if (role == EntityRole.PLAYER) {
                String characterPrefab = entry.prefabPath != null ? entry.prefabPath : config.settings.characterPrefab;
                entityFactory.createPlayer(entry.x, entry.y, "assets/data/configs/session.toml", characterPrefab,
                        config.settings.startingEquipment, entry.componentOverrides);
            } else if (roleStr.equals("SPAWNER")) {
                createSpawner(entry);
            } else if (entry.prefabPath != null) {
                entityFactory.instantiate(role, entry.prefabPath, entry.x, entry.y, entry.componentOverrides);
            }
        }
    }

    private void createSpawner(MapConfig.EntityEntry entry) {
        if (entry.componentOverrides != null && !entry.componentOverrides.isEmpty()) {
            // A spawner builds its units at runtime from its pool, so it has no prefab to override.
            pl.shooter.engine.logging.EngineLoggers.ENGINE.warn(
                    "Ignoring '{}' component overrides {} on a SPAWNER object — overrides only apply to prefab-instantiated entities.",
                    ComponentOverrideParser.PREFIX, entry.componentOverrides.keySet());
        }

        pl.shooter.engine.ecs.EntityManager em = entityFactory.getEntityManager();
        pl.shooter.engine.ecs.Entity spawner = em.createEntity();
        em.addComponent(spawner, new pl.shooter.engine.ecs.components.TransformComponent(entry.x, entry.y));
        
        pl.shooter.engine.ecs.components.SpawnerComponent sc = new pl.shooter.engine.ecs.components.SpawnerComponent();
        
        // Map properties to SpawnerComponent
        if (entry.properties.containsKey("type")) {
            sc.type = pl.shooter.engine.ecs.components.SpawnerComponent.SpawnerType.valueOf(entry.properties.get("type").toString().toUpperCase());
        }
        if (entry.properties.containsKey("interval")) {
            sc.interval = Float.parseFloat(entry.properties.get("interval").toString());
            // SpawningSystem toggles interval between alertInterval and originalInterval once it
            // knows where the player is, so the map's value has to become the new resting value —
            // otherwise it is silently replaced by the component default after the first frame.
            sc.originalInterval = sc.interval;
        }
        if (entry.properties.containsKey("maxActive")) {
            sc.maxActive = Integer.parseInt(entry.properties.get("maxActive").toString());
        }
        if (entry.properties.containsKey("totalToSpawn")) {
            sc.totalToSpawn = Integer.parseInt(entry.properties.get("totalToSpawn").toString());
        }
        if (entry.properties.containsKey("minWave")) {
            sc.minWave = Integer.parseInt(entry.properties.get("minWave").toString());
        }
        if (entry.properties.containsKey("requiresSighting")) {
            sc.requiresSighting = Boolean.parseBoolean(entry.properties.get("requiresSighting").toString());
        }
        if (entry.properties.containsKey("enemyPool")) {
            String pool = entry.properties.get("enemyPool").toString();
            for (String p : pool.split(",")) {
                sc.entityPool.add(p.trim());
            }
        } else if (entry.prefabPath != null) {
            sc.entityPool.add(entry.prefabPath);
        }

        sc.width = entry.width;
        sc.height = entry.height;
        
        em.addComponent(spawner, sc);
        pl.shooter.engine.logging.EngineLoggers.ENGINE.trace("Created spawner entity {} at ({}, {}) with type={}, requiresSighting={}", spawner.getId(), entry.x, entry.y, sc.type, sc.requiresSighting);
    }
}
