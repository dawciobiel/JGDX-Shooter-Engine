package pl.shooter.engine.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.ecs.Component;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.MetadataComponent;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.world.MapData;
import pl.shooter.engine.world.MapService;
import pl.shooter.engine.config.ConfigService;

import java.util.Map;
import java.util.Set;

/**
 * Manages saving and loading game states.
 */
public class SaveService {
    private static final Logger logger = EngineLoggers.ENGINE;
    private final EntityManager entityManager;
    private final PrefabService prefabService;
    private final MapService mapService;
    private final ConfigService configService;
    private final ObjectMapper mapper;

    public SaveService(EntityManager entityManager, PrefabService prefabService, MapService mapService, ConfigService configService) {
        this.entityManager = entityManager;
        this.prefabService = prefabService;
        this.mapService = mapService;
        this.configService = configService;
        this.mapper = JsonService.getMapper().copy();
        this.mapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    public void saveGame(String saveName, String currentMapId) {
        String fileName = saveName.endsWith(".sav") ? saveName : saveName + ".sav";
        logger.info("Saving game to: {}", fileName);
        
        SaveSnapshot state = new SaveSnapshot();
        state.mapId = currentMapId;

        Set<Entity> allEntities = entityManager.getAllEntities();
        for (Entity entity : allEntities) {
            MetadataComponent metadata = entityManager.getComponent(entity, MetadataComponent.class);
            
            EntitySnapshot snapshot = new EntitySnapshot(
                entity.getId(),
                metadata != null && metadata.role != null ? metadata.role.name() : "OBJECT",
                metadata != null ? metadata.prefabPath : null
            );

            Map<Class<? extends Component>, Component> components = entityManager.getComponents(entity);
            for (Map.Entry<Class<? extends Component>, Component> entry : components.entrySet()) {
                String alias = prefabService.getComponentAlias(entry.getKey());
                if (alias != null) {
                    snapshot.components.put(alias, entry.getValue());
                }
            }
            state.entities.add(snapshot);
        }

        try {
            FileHandle file = Gdx.files.local("saves/" + fileName);
            if (!file.parent().exists()) {
                file.parent().mkdirs();
            }
            file.writeString(mapper.writeValueAsString(state), false);
            logger.info("Game saved successfully: {}", file.path());
        } catch (Exception e) {
            logger.error("Failed to save game: {}", e.getMessage(), e);
        }
    }

    public SaveSnapshot loadGameState(String saveName) {
        String fileName = saveName.endsWith(".sav") ? saveName : saveName + ".sav";
        FileHandle file = Gdx.files.local("saves/" + fileName);
        
        if (!file.exists()) {
            logger.error("Save file not found: {}", file.path());
            return null;
        }

        try {
            return mapper.readValue(file.readString(), SaveSnapshot.class);
        } catch (Exception e) {
            logger.error("Failed to load game state: {}", e.getMessage(), e);
            return null;
        }
    }

    public void restoreGameState(SaveSnapshot state) {
        if (state == null) return;

        logger.info("Restoring game state for map: {}", state.mapId);
        
        // 1. Clear current world
        entityManager.clear();

        // 2. Load map (without default spawns)
        MapData mapData = mapService.loadMap(state.mapId);
        // Note: MapService.loadMap only loads data, it doesn't spawn.

        // 3. Restore entities
        int maxId = 0;
        for (EntitySnapshot snapshot : state.entities) {
            Entity entity = entityManager.restoreEntity(snapshot.id);
            maxId = Math.max(maxId, snapshot.id);

            for (Map.Entry<String, Object> entry : snapshot.components.entrySet()) {
                Class<? extends Component> componentClass = prefabService.getComponentClass(entry.getKey());
                if (componentClass != null) {
                    try {
                        Component component = mapper.convertValue(entry.getValue(), componentClass);
                        entityManager.addComponent(entity, component);
                    } catch (Exception e) {
                        logger.error("Failed to restore component {} for entity {}: {}", entry.getKey(), snapshot.id, e.getMessage());
                    }
                }
            }
        }

        // 4. Update ID counter
        entityManager.setNextEntityId(maxId + 1);

        // 5. Post-load fix-up for transient references
        fixupTransientReferences();

        logger.info("Restored {} entities. Next ID: {}", state.entities.size(), maxId + 1);
    }

    private void fixupTransientReferences() {
        logger.debug("Fixing up transient references and renderers for {} entities", entityManager.getAllEntities().size());
        pl.shooter.engine.assets.AssetService assetService = configService.getAssetLoader() != null ? configService.getAssetLoader().getAssetService() : null;

        for (Entity entity : entityManager.getAllEntities()) {
            pl.shooter.engine.ecs.components.SteeringComponent sc = entityManager.getComponent(entity, pl.shooter.engine.ecs.components.SteeringComponent.class);
            if (sc != null) {
                sc.transform = entityManager.getComponent(entity, pl.shooter.engine.ecs.components.TransformComponent.class);
                sc.velocity = entityManager.getComponent(entity, pl.shooter.engine.ecs.components.VelocityComponent.class);
            }

            pl.shooter.engine.ecs.components.RendererComponent rc = entityManager.getComponent(entity, pl.shooter.engine.ecs.components.RendererComponent.class);
            if (rc != null) {
                rc.renderer = pl.shooter.engine.graphics.CharacterRendererFactory.create(rc, configService.getEngineConfig(), assetService);
            }

            if ("SPRITE".equalsIgnoreCase(configService.getEngineConfig().rendererMode)) {
                pl.shooter.engine.ecs.components.AnimationComponent anim = entityManager.getComponent(entity, pl.shooter.engine.ecs.components.AnimationComponent.class);
                if (anim != null && assetService != null) {
                    for (java.util.Map.Entry<pl.shooter.engine.ecs.components.AnimationComponent.State, pl.shooter.engine.ecs.components.AnimationComponent.AnimationData> entry : anim.config.entrySet()) {
                        pl.shooter.engine.ecs.components.AnimationComponent.State state = entry.getKey();
                        pl.shooter.engine.ecs.components.AnimationComponent.AnimationData data = entry.getValue();
                        if ("ATLAS".equalsIgnoreCase(data.type)) {
                            String resolvedPath = assetService.resolvePath(data.path, "sprites");
                            if (resolvedPath != null) {
                                com.badlogic.gdx.graphics.g2d.TextureAtlas atlas = assetService.getAtlas(resolvedPath);
                                com.badlogic.gdx.utils.Array<com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion> regions = atlas.findRegions(data.region);
                                if (regions != null && regions.size > 0) {
                                    com.badlogic.gdx.graphics.g2d.Animation<com.badlogic.gdx.graphics.g2d.TextureRegion> animation = 
                                        new com.badlogic.gdx.graphics.g2d.Animation<>(data.frameDuration, regions);
                                    anim.addAnimation(state, animation);
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
