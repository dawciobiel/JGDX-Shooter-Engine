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
    private final ObjectMapper tomlMapper;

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
        this.tomlMapper = JsonService.getTomlMapper();
    }

    public void setAssetService(AssetService assetService) {
        this.assetLoader = new AssetLoader(assetService);
    }

    public void registerBuilders(EngineConfig engineConfig, EntityManager entityManager, PrefabService prefabService) {
        builders.register(new PlayerBuilder()); // For session.toml
        builders.register(new PrefabEntityBuilder("CHARACTER", entityManager, prefabService, engineConfig));
        builders.register(new PrefabEntityBuilder(EntityRole.ENEMY.name(), entityManager, prefabService, engineConfig));
        builders.register(new PrefabEntityBuilder(EntityRole.OBJECT.name(), entityManager, prefabService, engineConfig));
        builders.register(new PrefabEntityBuilder(EntityRole.AMMUNITION.name(), entityManager, prefabService, engineConfig));
        builders.register(new PrefabEntityBuilder(EntityRole.PROJECTILE.name(), entityManager, prefabService, engineConfig));
        builders.register(new PrefabEntityBuilder(EntityRole.WEAPON.name(), entityManager, prefabService, engineConfig));
    }

    public ConfigLoader getConfigLoader() {
        return loader;
    }

    public Engine getEngine() {
        return engine;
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

    // --- Legacy / Core config methods ---

    public EngineConfig getEngineConfig() {
        if (engineConfig == null) {
            engineConfig = loadExternalConfig("engine.toml", EngineConfig.class);
            if (engineConfig == null) engineConfig = new EngineConfig();
        }
        return engineConfig;
    }

    public RenderingConfig getRenderingConfig() {
        if (renderingConfig == null) {
            renderingConfig = loadExternalConfig("rendering.toml", RenderingConfig.class);
            if (renderingConfig == null) renderingConfig = new RenderingConfig();
        }
        return renderingConfig;
    }

    public PhysicsConfig getPhysicsConfig() {
        if (physicsConfig == null) {
            physicsConfig = loadExternalConfig("physics.toml", PhysicsConfig.class);
            if (physicsConfig == null) physicsConfig = new PhysicsConfig();
        }
        return physicsConfig;
    }

    public InputConfig getUserInputConfig() {
        if (userInputConfig == null) {
            userInputConfig = loadExternalConfig("input.toml", InputConfig.class);
        }
        return userInputConfig;
    }

    public GameplayConfig getGameplayConfig() {
        if (gameplayConfig == null) {
            String path = "data/configs/game.json";
            gameplayConfig = loadAssetConfig(path, GameplayConfig.class);
            if (gameplayConfig == null) gameplayConfig = new GameplayConfig();
        }
        return gameplayConfig;
    }

    public InputConfig getDefaultInputConfig() {
        if (defaultInputConfig == null) {
            String path = "data/configs/input.json";
            defaultInputConfig = loadAssetConfig(path, InputConfig.class);
            if (defaultInputConfig == null) defaultInputConfig = new InputConfig();
        }
        return defaultInputConfig;
    }

    public <T> T loadAssetConfig(String internalPath, Class<T> dataClass) {
        if (Gdx.files == null) return null;
        FileHandle handle = Gdx.files.internal(internalPath);
        if (handle.exists()) {
            ObjectMapper mapper = internalPath.endsWith(".toml") ? tomlMapper : jsonMapper;
            return unwrap(handle, dataClass, mapper);
        }
        return null;
    }

    private <T> T loadExternalConfig(String fileName, Class<T> dataClass) {
        String fullPath = "assets/data/configs/" + fileName;
        File file = new File(fullPath);
        if (file.exists()) {
            try (FileInputStream is = new FileInputStream(file)) {
                JavaType type = tomlMapper.getTypeFactory().constructParametricType(DataWrapper.class, dataClass);
                DataWrapper<T> wrapper = tomlMapper.readValue(is, type);
                return wrapper.data;
            } catch (Exception e) {
                EngineLoggers.ENGINE.error("Error loading external config {}: {}", fullPath, e.getMessage());
            }
        }
        return null;
    }

    private <T> T unwrap(FileHandle file, Class<T> dataClass, ObjectMapper currentMapper) {
        String content = file.readString();
        try {
            JavaType type = currentMapper.getTypeFactory().constructParametricType(DataWrapper.class, dataClass);
            DataWrapper<T> wrapper = currentMapper.readValue(content, type);
            if (wrapper != null && wrapper.data != null) return wrapper.data;
        } catch (Exception ignored) {}

        try {
            return currentMapper.readValue(content, dataClass);
        } catch (Exception e) {
            EngineLoggers.ENGINE.error("Error unwrapping {}: {}", file.path(), e.getMessage());
            return null;
        }
    }
}
