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
    private AudioConfig audioConfig;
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
        return get(path, null);
    }

    /**
     * Builds the configured object, applying per-instance component overrides
     * (component alias &rarr; field values) on top of the prefab.
     */
    public <T> T get(String path, java.util.Map<String, Object> componentOverrides) {
        ConfigNode node = registry.getOrLoad(path, loader);
        if (assetLoader != null) assetLoader.enqueue(node, LoadStrategy.LAZY);
        return builders.build(node, assetLoader, componentOverrides);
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

    /**
     * The audio mix — how loud each kind of sound is against the others. See {@link AudioConfig} for
     * how it combines with the player's volume sliders in session.toml.
     */
    public AudioConfig getAudioConfig() {
        if (audioConfig == null) {
            String fullPath = "assets/data/configs/audio.toml";
            try {
                ConfigNode node = loader.load(fullPath);
                ConfigValidator.getAudioSpec().correct(node.getConfig());
                Object data = node.getConfig().get("data");
                if (data != null) {
                    audioConfig = mapper.map(data, AudioConfig.class);
                } else {
                    audioConfig = mapper.map(node.getConfig(), AudioConfig.class);
                }
            } catch (Exception e) {
                // The compiled defaults are the same numbers the file ships with, so falling back
                // here changes the mix by nothing — but it does mean an unreadable file is only ever
                // visible in the log, which is why it is logged at error rather than swallowed.
                EngineLoggers.ENGINE.error("Error loading audio config: {}", e.getMessage());
                audioConfig = new AudioConfig();
            }
        }
        return audioConfig;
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
            gameplayConfig = loadAssetConfig("assets/data/configs/game.json", GameplayConfig.class);
            if (gameplayConfig == null) gameplayConfig = new GameplayConfig();
        }
        return gameplayConfig;
    }

    public InputConfig getDefaultInputConfig() {
        if (defaultInputConfig == null) {
            defaultInputConfig = loadAssetConfig("assets/data/configs/input.json", InputConfig.class);
            if (defaultInputConfig == null) defaultInputConfig = new InputConfig();
        }
        return defaultInputConfig;
    }
}
