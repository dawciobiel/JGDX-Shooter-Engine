package pl.shooter.engine.context;

import pl.shooter.engine.Engine;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.assets.AudioService;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.config.models.InputConfig;
import pl.shooter.engine.config.models.PlayerConfig;
import pl.shooter.engine.config.models.RenderingConfig;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.narrative.NarrativeService;
import pl.shooter.engine.save.SaveService;
import pl.shooter.engine.world.MapService;

/**
 * Central container for all engine services and configurations.
 * Simplifies dependency injection across the engine.
 */
public class GameContext {
    public Engine engine;
    public EntityManager entityManager;
    public AssetService assetService;
    public AudioService audioService;
    public ConfigService configService;
    public PrefabService prefabService;
    public EntityFactory entityFactory;
    public MapService mapService;
    public EventBus eventBus;
    public SaveService saveService;
    public NarrativeService narrativeService;

    public EngineConfig engineConfig;
    public RenderingConfig renderingConfig;
    public GameplayConfig gameplayConfig;
    public InputConfig userInputConfig;
    public InputConfig defaultInputConfig;
    public PlayerConfig playerConfig;

    public GameContext(Engine engine, EntityManager entityManager, AssetService assetService, AudioService audioService, 
                       ConfigService configService, PrefabService prefabService, EntityFactory entityFactory, 
                       MapService mapService, EventBus eventBus, SaveService saveService, NarrativeService narrativeService,
                       EngineConfig engineConfig, RenderingConfig renderingConfig, GameplayConfig gameplayConfig, 
                       InputConfig userInputConfig, InputConfig defaultInputConfig, PlayerConfig playerConfig) {
        this.engine = engine;
        this.entityManager = entityManager;
        this.assetService = assetService;
        this.audioService = audioService;
        this.configService = configService;
        this.prefabService = prefabService;
        this.entityFactory = entityFactory;
        this.mapService = mapService;
        this.eventBus = eventBus;
        this.saveService = saveService;
        this.narrativeService = narrativeService;
        this.engineConfig = engineConfig;
        this.renderingConfig = renderingConfig;
        this.gameplayConfig = gameplayConfig;
        this.userInputConfig = userInputConfig;
        this.defaultInputConfig = defaultInputConfig;
        this.playerConfig = playerConfig;
    }
}
