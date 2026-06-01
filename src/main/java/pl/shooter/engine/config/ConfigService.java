package pl.shooter.engine.config;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.shooter.engine.Engine;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.loader.*;
import pl.shooter.engine.config.models.*;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.EntityRole;
import pl.shooter.engine.logging.EngineLoggers;

import java.io.File;
import java.io.FileInputStream;

/**
 * Professional Config Service - Facade for the multi-layered configuration system.
 */
public class ConfigService {
    private final ConfigLoader loader;
    private final ConfigRegistry registry;
    private AssetLoader assetLoader;
    private final EntityBuilderRegistry builders;

    private final ObjectMapper jsonMapper;
    private final ConfigMapper mapper;

    private EngineConfig engineConfig;
    private RenderingConfig renderingConfig;
    private PhysicsConfig physicsConfig;
    private InputConfig userInputConfig;
    private GameplayConfig gameplayConfig;
    private InputConfig defaultInputConfig;
    
    private Engine engine;

    public ConfigService() {
        this.loader = new ConfigLoader();
        this.registry = new ConfigRegistry();
        this.builders = new EntityBuilderRegistry();
        
        this.jsonMapper = JsonService.getMapper();
        this.mapper = new ConfigMapper(jsonMapper);
    }

    public void setAssetService(AssetService assetService) {
        this.assetLoader = new AssetLoader(assetService);
    }

    public AssetLoader getAssetLoader() {
        return assetLoader;
    }

    public void registerBuilders(EngineConfig engineConfig, EntityManager entityManager, PrefabService prefabService) {
        builders.register(new PlayerBuilder()); // For session.toml
        builders.register(new PrefabEntityBuilder("CHARACTER", entityManager, prefabService, engineConfig)); // For character prefabs
        builders.register(new PrefabEntityBuilder(EntityRole.ENEMY.name(), entityManager, prefabService, engineConfig));
        builders.register(new PrefabEntityBuilder(EntityRole.NEUTRAL.name(), entityManager, prefabService, engineConfig));
        builders.register(new PrefabEntityBuilder(EntityRole.OBJECT.name(), entityManager, prefabService, engineConfig));
        builders.register(new PrefabEntityBuilder(EntityRole.AMMUNITION.name(), entityManager, prefabService, engineConfig));
        builders.register(new PrefabEntityBuilder(EntityRole.PROJECTILE.name(), entityManager, prefabService, engineConfig));
        builders.register(new PrefabEntityBuilder(EntityRole.WEAPON.name(), entityManager, prefabService, engineConfig));
    }

    public ConfigLoader getConfigLoader() {
        return loader;
    }

    public void preload(String path) {
        ConfigNode node = registry.getOrLoad(path, loader);
        if (assetLoader != null) assetLoader.enqueue(node, LoadStrategy.EAGER);
    }

    public <T> T get(String path) {
        ConfigNode node = registry.getOrLoad(path, loader);
        if (assetLoader != null) assetLoader.enqueue(node, LoadStrategy.LAZY);
        return builders.build(node, assetLoader);
    }

    public <T> T loadAssetConfig(String path, Class<T> dataClass) {
        ConfigNode node = registry.getOrLoad(path, loader);
        Object data = node.getConfig().get("data");
        if (data != null) {
            return mapper.map(data, dataClass);
        }
        return mapper.map(node.getConfig(), dataClass);
    }

    // --- Legacy / Core config methods ---

    public EngineConfig getEngineConfig() {
        if (engineConfig == null) {
            // Break recursion: load base config without calling getEngineConfig()
            String fullPath = "assets/data/configs/engine.toml";
            EngineLoggers.ENGINE.debug("Loading base engine config: {}", fullPath);
            try {
                ConfigNode node = loader.load(fullPath);
                ConfigValidator.getEngineSpec().correct(node.getConfig());
                Object data = node.getConfig().get("data");
                if (data != null) {
                    engineConfig = mapper.map(data, EngineConfig.class);
                } else {
                    engineConfig = mapper.map(node.getConfig(), EngineConfig.class);
                }
            } catch (Exception e) {
                EngineLoggers.ENGINE.error("Failed to load engine config: {}", e.getMessage());
                engineConfig = new EngineConfig();
            }
        }
        return engineConfig;
    }

    public RenderingConfig getRenderingConfig() {
        if (renderingConfig == null) {
            String fullPath = "assets/data/configs/rendering.toml";
            try {
                ConfigNode node = loader.load(fullPath);
                ConfigValidator.getRenderingSpec().correct(node.getConfig());
                renderingConfig = mapper.map(node.getConfig(), RenderingConfig.class);
            } catch (Exception e) {
                EngineLoggers.ENGINE.error("Error loading rendering config: {}", e.getMessage());
                renderingConfig = new RenderingConfig();
            }
        }
        return renderingConfig;
    }

    public PhysicsConfig getPhysicsConfig() {
        if (physicsConfig == null) {
            String fullPath = "assets/data/configs/physics.toml";
            try {
                ConfigNode node = loader.load(fullPath);
                ConfigValidator.getPhysicsSpec().correct(node.getConfig());
                Object data = node.getConfig().get("data");
                if (data != null) {
                    physicsConfig = mapper.map(data, PhysicsConfig.class);
                } else {
                    physicsConfig = mapper.map(node.getConfig(), PhysicsConfig.class);
                }
            } catch (Exception e) {
                EngineLoggers.ENGINE.error("Error loading physics config: {}", e.getMessage());
                physicsConfig = new PhysicsConfig();
            }
        }
        return physicsConfig;
    }

    public InputConfig getUserInputConfig() {
        if (userInputConfig == null) {
            String fullPath = "assets/data/configs/input.toml";
            try {
                ConfigNode node = loader.load(fullPath);
                ConfigValidator.getInputSpec().correct(node.getConfig());
                Object data = node.getConfig().get("data");
                if (data != null) {
                    userInputConfig = mapper.map(data, InputConfig.class);
                } else {
                    userInputConfig = mapper.map(node.getConfig(), InputConfig.class);
                }
            } catch (Exception e) {
                EngineLoggers.ENGINE.error("Error loading user input config: {}", e.getMessage());
            }
        }
        return userInputConfig;
    }

    public GameplayConfig getGameplayConfig() {
        if (gameplayConfig == null) {
            gameplayConfig = loadAssetConfig("data/configs/game.json", GameplayConfig.class);
            if (gameplayConfig == null) gameplayConfig = new GameplayConfig();
        }
        return gameplayConfig;
    }

    public InputConfig getDefaultInputConfig() {
        if (defaultInputConfig == null) {
            defaultInputConfig = loadAssetConfig("data/configs/input.json", InputConfig.class);
            if (defaultInputConfig == null) defaultInputConfig = new InputConfig();
        }
        return defaultInputConfig;
    }

    private <T> T loadExternalConfig(String fileName, Class<T> dataClass) {
        // This method is now effectively replaced by specific getters with validation
        // but kept for generic external loads if needed (without validation).
        String fullPath = "assets/data/configs/" + fileName;
        EngineLoggers.ENGINE.debug("Attempting to load external config: {}", fullPath);
        try {
            ConfigNode node = loader.load(fullPath);
            Object data = node.getConfig().get("data");
            if (data != null) {
                return mapper.map(data, dataClass);
            }
            return mapper.map(node.getConfig(), dataClass);
        } catch (Exception e) {
            EngineLoggers.ENGINE.error("Error loading external config {}: {}", fullPath, e.getMessage());
            return null;
        }
    }
}
