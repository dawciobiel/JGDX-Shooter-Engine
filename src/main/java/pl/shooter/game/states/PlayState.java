package pl.shooter.game.states;

import java.util.List;

import org.slf4j.Logger;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import pl.shooter.engine.context.GameContext;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.PlayerStatsComponent;
import pl.shooter.engine.ecs.components.ScoreComponent;
import pl.shooter.engine.ecs.components.TimeOfDayComponent;
import pl.shooter.engine.ecs.components.WeatherComponent;
import pl.shooter.engine.ecs.systems.AISystem;
import pl.shooter.engine.ecs.systems.AmbientSoundSystem;
import pl.shooter.engine.ecs.systems.AnimationSystem;
import pl.shooter.engine.ecs.systems.AttachmentSystem;
import pl.shooter.engine.ecs.systems.BehaviorTreeSystem;
import pl.shooter.engine.ecs.systems.BurningSystem;
import pl.shooter.engine.ecs.systems.CollisionSystem;
import pl.shooter.engine.ecs.systems.CombatSystem;
import pl.shooter.engine.ecs.systems.DamageSystem;
import pl.shooter.engine.ecs.systems.DecalSystem;
import pl.shooter.engine.ecs.systems.DecisionSystem;
import pl.shooter.engine.ecs.systems.DetonationSystem;
import pl.shooter.engine.ecs.systems.DialogueInputSystem;
import pl.shooter.engine.ecs.systems.DialogueSystem;
import pl.shooter.engine.ecs.systems.HitNotificationSystem;
import pl.shooter.engine.ecs.systems.InputSystem;
import pl.shooter.engine.ecs.systems.InteractionSystem;
import pl.shooter.engine.ecs.systems.ItemPickupSystem;
import pl.shooter.engine.ecs.systems.UsableItemSystem;
import pl.shooter.engine.input.ControlsLegend;
import pl.shooter.engine.ecs.systems.LightSystem;
import pl.shooter.engine.ecs.systems.LocalAvoidanceSystem;
import pl.shooter.engine.ecs.systems.MapCompletionSystem;
import pl.shooter.engine.ecs.systems.MapSystem;
import pl.shooter.engine.ecs.systems.MovementSystem;
import pl.shooter.engine.ecs.systems.MultiKillSystem;
import pl.shooter.engine.ecs.systems.TauntSystem;
import pl.shooter.engine.ecs.systems.ParticleUpdateSystem;
import pl.shooter.engine.ecs.systems.PathfindingSystem;
import pl.shooter.engine.ecs.systems.PlayerStatsSystem;
import pl.shooter.engine.ecs.systems.ProjectileSystem;
import pl.shooter.engine.ecs.systems.PushingSystem;
import pl.shooter.engine.ecs.systems.RenderSystem;
import pl.shooter.engine.ecs.systems.SoundSystem;
import pl.shooter.engine.ecs.systems.SpawningSystem;
import pl.shooter.engine.ecs.systems.SteeringSystem;
import pl.shooter.engine.ecs.systems.TriggerSystem;
import pl.shooter.engine.ecs.systems.TimeOfDaySystem;
import pl.shooter.engine.ecs.systems.WeatherSystem;
import pl.shooter.engine.ecs.systems.UISystem;
import pl.shooter.engine.ecs.systems.WaveSystem;
import pl.shooter.engine.events.MapCompletedEvent;
import pl.shooter.engine.events.MessageEvent;
import pl.shooter.engine.graphics.AmbientSettings;
import pl.shooter.engine.hud.RunSummary;
import pl.shooter.engine.graphics.DayNightCycle;
import pl.shooter.engine.graphics.WeatherType;
import pl.shooter.engine.input.InputMapper;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.state.GameState;
import pl.shooter.engine.state.GameStateManager;
import pl.shooter.engine.world.MapCompletionConfig;
import pl.shooter.engine.world.MapData;
import pl.shooter.engine.world.MapMetadata;
import pl.shooter.engine.world.TiledGameMap;

/**
 * Main gameplay state.
 */
public class PlayState extends GameState {
    private static final Logger logger = EngineLoggers.ENGINE;
    private final GameContext context;
    private final MapData mapData;
    private final InputMapper inputMapper;
    private final SpriteBatch spriteBatch;
    private final ShapeRenderer shapeRenderer;
    private final Viewport uiViewport;
    private final String mapPath;
    private boolean isGameOver = false;
    private boolean awaitingSummaryContinue = false;
    private boolean helpOpen = false;
    /** Entity holding the environment state (time of day, weather); created on demand. */
    private Entity environment = null;
    private String summaryNextMap = null;

    public PlayState(GameStateManager gsm, String mapPath, GameContext context, MapData mapData) {
        this(gsm, mapPath, context, mapData, true);
    }

    public PlayState(GameStateManager gsm, String mapPath, GameContext context, MapData mapData, boolean shouldSpawnEntities) {
        super(gsm);
        pl.shooter.engine.utils.CursorUtils.showSystemCursor();
        pl.shooter.engine.utils.CursorUtils.hideSystemCursor();
        this.mapPath = mapPath;
        this.context = context;
        this.mapData = mapData;
        
        this.inputMapper = new InputMapper(context.defaultInputConfig, context.userInputConfig);
        this.spriteBatch = new SpriteBatch();
        this.shapeRenderer = new ShapeRenderer();
        this.uiViewport = new FitViewport(context.renderingConfig.getWidth(), context.renderingConfig.getHeight());
        
        initializeSystems(shouldSpawnEntities);
    }

    private void initializeSystems(boolean shouldSpawnEntities) {

        TiledGameMap map = new TiledGameMap(mapData.tiledMap);
        RenderSystem renderSystem = new RenderSystem(context.entityManager, context.assetService, spriteBatch, shapeRenderer, context.renderingConfig, context.eventBus);
        
        renderSystem.init(context.engineConfig, context.gameplayConfig);
        renderSystem.setMap(map);
        renderSystem.setShowDebugPaths(context.engineConfig.debug.showPaths);
        renderSystem.setShowDebugHitboxes(context.engineConfig.debug.showHitboxes);
        renderSystem.setShowEnemySight(context.engineConfig.debug.showEnemySight);

        // Per-map "render" section wins over rendering.toml; a map may also switch the lighting
        // pass off entirely, in which case no light system is created at all.
        AmbientSettings ambient = AmbientSettings.from(mapData.metadata, context.renderingConfig);
        if (ambient.lightingEnabled()) {
            LightSystem lightSystem = new LightSystem(context.entityManager, spriteBatch);
            lightSystem.setAmbientColor(ambient.r(), ambient.g(), ambient.b(), ambient.a(), ambient.brightness());
            renderSystem.setLightSystem(lightSystem);
            initializeDayNightCycle(ambient, lightSystem);
        }
        WeatherSystem weatherSystem = initializeWeather(renderSystem);
        logger.debug("Lighting for map {}: {}", mapPath, ambient);

        DialogueSystem dialogueSystem = new DialogueSystem(context.entityManager, context.eventBus, context.narrativeService.getDialogues());
        context.engine.addSystem(dialogueSystem);
        context.engine.setDialogueSystem(dialogueSystem);
        context.engine.addSystem(new DialogueInputSystem(context.entityManager, dialogueSystem));

        UISystem uiSystem = new UISystem(context.entityManager, context.assetService, spriteBatch, shapeRenderer, context.renderingConfig, context.eventBus, dialogueSystem, context.narrativeService.getI18n());
        uiSystem.loadHUDLayout(mapPath);

        AISystem aiSystem = new AISystem(context.entityManager, context.eventBus);
        aiSystem.setMap(map);

        context.engine.addSystem(new InputSystem(context.entityManager, context.eventBus, renderSystem.getCamera(), inputMapper));
        PathfindingSystem pathfindingSystem = new PathfindingSystem(context.entityManager, map, context.eventBus);
        context.engine.addSystem(pathfindingSystem);
        aiSystem.setGraph(pathfindingSystem.getGraph());
        context.engine.addSystem(aiSystem);
        context.engine.addSystem(new SteeringSystem(context.entityManager)); 
        context.engine.addSystem(new CombatSystem(context.entityManager, context.eventBus, context.entityFactory, context.configService, context.prefabService, map, context.renderingConfig));
        context.engine.addSystem(new ProjectileSystem(context.entityManager));
        context.engine.addSystem(new DetonationSystem(context.entityManager, inputMapper, context.eventBus));
        BehaviorTreeSystem bts = new BehaviorTreeSystem(context.entityManager, context.eventBus, context.assetService);
        bts.setMap(map);
        context.engine.addSystem(bts);
        context.engine.addSystem(new DecalSystem(context.entityManager));
        context.engine.addSystem(new ParticleUpdateSystem(context.entityManager));
        context.engine.addSystem(new AttachmentSystem(context.entityManager));
        context.engine.addSystem(new PushingSystem(context.entityManager, map));
        context.engine.addSystem(new InteractionSystem(context.entityManager, context.eventBus));
        context.engine.addSystem(new ItemPickupSystem(context.entityManager, context.eventBus, inputMapper, context.entityFactory, context.gameplayConfig));
        context.engine.addSystem(new UsableItemSystem(context.entityManager, inputMapper));
        context.engine.addSystem(new MapSystem(context.entityManager, map, context.eventBus));
        context.engine.addSystem(new LocalAvoidanceSystem(context.entityManager, map));
        context.engine.addSystem(new MovementSystem(context.entityManager, map, context.configService, context.eventBus)); 
        context.engine.addSystem(new TriggerSystem(context.engine.getEntityManager(), context.eventBus));
        context.engine.addSystem(new HitNotificationSystem(context.entityManager, context.eventBus));
        DecisionSystem decisionSystem = new DecisionSystem(context.engine.getEntityManager(), context.configService);
        decisionSystem.setMap(map);
        context.engine.addSystem(decisionSystem);
        CollisionSystem collisionSystem = new CollisionSystem(context.engine.getEntityManager(), context.eventBus, context.entityFactory, context.configService);
        collisionSystem.setMap(map);
        context.engine.addSystem(collisionSystem);
        context.engine.addSystem(new BurningSystem(context.entityManager));
        context.engine.addSystem(new DamageSystem(context.entityManager, context.eventBus, context.entityFactory, context.gameplayConfig, context.configService));
        context.engine.addSystem(new PlayerStatsSystem(context.entityManager, context.eventBus, context.configService));
        context.engine.addSystem(new SoundSystem(context.entityManager, context.eventBus, context.audioService, context.assetService, context.playerConfig, context.configService.getAudioConfig()));
        AmbientSoundSystem ambientSoundSystem = new AmbientSoundSystem(context.entityManager, context.eventBus, context.audioService, context.assetService);
        if (mapData.metadata != null && mapData.metadata.audio != null) {
            ambientSoundSystem.setSoundscape(mapData.metadata.audio.soundscape);
            ambientSoundSystem.setBackgroundMusic(
                    mapData.metadata.audio.backgroundMusic,
                    context.playerConfig.audio.musicVolume * context.playerConfig.audio.masterVolume);
        }
        if (weatherSystem != null) {
            weatherSystem.setAmbientSound(ambientSoundSystem);
        }
        context.engine.addSystem(ambientSoundSystem);
        context.engine.addSystem(new MultiKillSystem(context.entityManager, context.eventBus, context.gameplayConfig));
        context.engine.addSystem(new TauntSystem(context.entityManager, context.eventBus, context.gameplayConfig));
        context.engine.addSystem(new AnimationSystem(context.entityManager));
        
        context.engine.addSystem(new SpawningSystem(context.entityManager, context.entityFactory, map, context.eventBus));
        
        context.engine.addSystem(new WaveSystem(context.entityManager, context.entityFactory, map, context.gameplayConfig));

        // Map Completion System (evaluates exit conditions)
        MapCompletionConfig completionConfig = resolveCompletionConfig();
        if (completionConfig != null && completionConfig.exitZoneId != null) {
            context.engine.addSystem(new MapCompletionSystem(context.entityManager, context.eventBus, completionConfig));
        }

        context.engine.addSystem(renderSystem);
        context.engine.addSystem(uiSystem);

        if (shouldSpawnEntities) {
            context.mapService.spawnEntities(mapData);
            // Fresh map: apply the running session score onto the new player (carried across maps).
            restoreSessionScore();
        }

        // Subscribe to map completion
        context.eventBus.subscribe(MapCompletedEvent.class, this::onMapCompleted);
        
        checkGameOver();
    }

    /**
     * The entity holding environment state (time of day, weather) for this map. Created on first
     * use so a map that declares neither feature pays nothing, and shared by both so triggers and
     * the save system see one place for the environment.
     */
    private Entity environmentEntity() {
        if (environment == null) {
            environment = context.entityManager.createEntity();
        }
        return environment;
    }

    /**
     * Wires the day/night cycle declared in the map's {@code render.dayNight} section. A map that
     * says nothing, disables the cycle or lists no keyframes keeps its static ambient colour.
     */
    private void initializeDayNightCycle(AmbientSettings ambient, LightSystem lightSystem) {
        if (mapData.metadata == null || mapData.metadata.render == null) return;

        MapMetadata.RenderSettings.DayNight config = mapData.metadata.render.dayNight;
        if (config == null || !config.enabled) return;

        DayNightCycle cycle = DayNightCycle.fromConfig(config.keyframes);
        if (cycle.isEmpty()) {
            logger.warn("Map {} enables the day/night cycle but declares no keyframes — keeping the static ambient", mapPath);
            return;
        }

        Entity entity = environmentEntity();
        context.entityManager.addComponent(entity,
                new TimeOfDayComponent(config.startTime, config.dayLengthSeconds, cycle));
        context.engine.addSystem(new TimeOfDaySystem(context.entityManager, entity, lightSystem, ambient));

        logger.debug("Day/night cycle for map {}: start={} dayLength={}s keyframes={}",
                mapPath, config.startTime, config.dayLengthSeconds, cycle.size());
    }

    /**
     * Wires the weather declared in the map's {@code render.weather} section. {@code NONE} (the
     * default) creates nothing at all, so maps without weather pay neither simulation nor draw call.
     *
     * <p>Weather is independent of {@code lightingEnabled}: precipitation is drawn inside the scene
     * buffer and fog on top of the composite, so both work with the lighting pass switched off.
     */
    private WeatherSystem initializeWeather(RenderSystem renderSystem) {
        if (mapData.metadata == null || mapData.metadata.render == null) return null;

        MapMetadata.RenderSettings.Weather config = mapData.metadata.render.weather;
        if (config == null || config.type == null || config.type == WeatherType.NONE) return null;

        Entity entity = environmentEntity();
        WeatherComponent weather = new WeatherComponent(config.type, config.intensity, config.windX, config.windY);
        if (config.fog != null) {
            weather.fogR = config.fog.r;
            weather.fogG = config.fog.g;
            weather.fogB = config.fog.b;
            weather.fogDensity = config.fog.density;
        }
        if (config.audio != null) {
            weather.audioLoop = config.audio.loop;
            weather.audioVolume = config.audio.volume;
        }
        context.entityManager.addComponent(entity, weather);

        WeatherSystem weatherSystem = new WeatherSystem(context.entityManager, entity, config.maxParticles);
        weatherSystem.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        context.engine.addSystem(weatherSystem);
        renderSystem.addEnvironmentLayer(weatherSystem.getParticleLayer());
        renderSystem.setFogOverlay(weatherSystem.getFogOverlay());

        logger.debug("Weather for map {}: type={} intensity={} wind=({},{}) maxParticles={} loop={}",
                mapPath, config.type, config.intensity, config.windX, config.windY, config.maxParticles,
                weather.audioLoop);
        return weatherSystem;
    }

    private MapCompletionConfig resolveCompletionConfig() {
        if (mapData.metadata != null && mapData.metadata.completion != null) {
            return mapData.metadata.completion;
        }
        return null;
    }

    private void onMapCompleted(MapCompletedEvent event) {
        // Show an end-of-map summary, freeze the whole world, and wait for the player to continue.
        // Freezing (instead of only disabling damage) prevents odd states like enemies swarming
        // the player, and blocks item pickups / any interaction while the summary is up.
        context.eventBus.publish(new MessageEvent(buildMapSummary(event.nextMap == null), 9999f));
        context.engine.setPaused(true);
        awaitingSummaryContinue = true;
        summaryNextMap = event.nextMap;
    }

    private void checkGameOver() {
        List<Entity> players = context.entityManager.getEntitiesWithComponents(PlayerComponent.class);
        if (players.isEmpty()) return;
        
        Entity player = players.getFirst();
        HealthComponent health = context.entityManager.getComponent(player, HealthComponent.class);
        
        boolean dead = (health != null && health.isDead);
        
        if (dead && !isGameOver) {
            isGameOver = true;
            context.eventBus.publish(new MessageEvent(buildGameOverSummary(), 9999f));
            // Freeze the world for the same reason the end-of-map summary does. Without this the
            // gameplay systems kept running behind the message: enemies went on swarming and
            // shooting the corpse, spawners kept spawning, and the corpse faded out from under the
            // summary. Restarting builds a fresh Engine in LoadingState, so the flag cannot leak
            // into the next run.
            context.engine.setPaused(true);
        }
    }

    /** Apply the running session score/kills (carried across maps) onto the freshly-spawned player. */
    private void restoreSessionScore() {
        Entity player = firstPlayerWithScore();
        if (player == null) return;
        ScoreComponent score = context.entityManager.getComponent(player, ScoreComponent.class);
        score.score = gsm.sessionScore;
        score.kills = gsm.sessionKills;
    }

    /** Snapshot the player's score/kills into the session so the next map keeps them. */
    private void captureSessionScore() {
        Entity player = firstPlayerWithScore();
        if (player == null) return;
        ScoreComponent score = context.entityManager.getComponent(player, ScoreComponent.class);
        gsm.sessionScore = score.score;
        gsm.sessionKills = score.kills;
    }

    private Entity firstPlayerWithScore() {
        List<Entity> players = context.entityManager
                .getEntitiesWithComponents(PlayerComponent.class, ScoreComponent.class);
        return players.isEmpty() ? null : players.getFirst();
    }

    /** What both end-of-run screens report: session score plus this map's kills and accuracy. */
    private record RunStats(int score, int kills, int accuracyPercent) {
    }

    /**
     * Reads the numbers off the player. Zeros when there is no player or the components are missing —
     * a summary with zeros is still a summary, and this runs at moments (death, map end) where
     * failing to show anything would be worse than showing nothing interesting.
     */
    private RunStats collectRunStats() {
        int score = 0;
        int kills = 0;
        int accuracy = 0;
        Entity player = firstPlayerWithScore();
        if (player != null) {
            ScoreComponent sc = context.entityManager.getComponent(player, ScoreComponent.class);
            if (sc != null) score = sc.score;
            PlayerStatsComponent ps = context.entityManager.getComponent(player, PlayerStatsComponent.class);
            if (ps != null) {
                kills = ps.getKills();
                accuracy = Math.round(ps.getAccuracy() * 100f);
            }
        }
        return new RunStats(score, kills, accuracy);
    }

    /** End-of-map summary text: total session score plus this map's kills and accuracy. */
    private String buildMapSummary(boolean finalMap) {
        RunStats stats = collectRunStats();
        return RunSummary.mapCompleted(finalMap, stats.score(), stats.kills(), stats.accuracyPercent());
    }

    /** Death summary: the same numbers as the end-of-map screen, so both endings read alike. */
    private String buildGameOverSummary() {
        RunStats stats = collectRunStats();
        return RunSummary.gameOver(stats.score(), stats.kills(), stats.accuracyPercent());
    }

    private void setHelpOpen(boolean open) {
        this.helpOpen = open;
        context.engine.setPaused(open);
        context.eventBus.publish(open ? buildHelp() : pl.shooter.engine.events.HelpEvent.hide());
    }

    /** Builds the controls legend (key | action rows) from the real key bindings. */
    private pl.shooter.engine.events.HelpEvent buildHelp() {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        rows.add(new String[]{"KLAWISZ", "AKCJA"});
        rows.add(new String[]{ControlsLegend.keys(inputMapper, pl.shooter.engine.input.GameAction.MOVE_UP), "Ruch w górę"});
        rows.add(new String[]{ControlsLegend.keys(inputMapper, pl.shooter.engine.input.GameAction.MOVE_DOWN), "Ruch w dół"});
        rows.add(new String[]{ControlsLegend.keys(inputMapper, pl.shooter.engine.input.GameAction.MOVE_LEFT), "Ruch w lewo"});
        rows.add(new String[]{ControlsLegend.keys(inputMapper, pl.shooter.engine.input.GameAction.MOVE_RIGHT), "Ruch w prawo"});
        rows.add(new String[]{ControlsLegend.mouse(inputMapper, pl.shooter.engine.input.GameAction.SHOOT), "Strzał"});
        addRow(rows, "Przeładuj", pl.shooter.engine.input.GameAction.RELOAD);
        addRow(rows, "Interakcja", pl.shooter.engine.input.GameAction.INTERACT);
        addRow(rows, "Podnieś przedmiot", pl.shooter.engine.input.GameAction.PICKUP_ITEM);
        addRow(rows, "Upuść broń", pl.shooter.engine.input.GameAction.DROP_ITEM);
        addRow(rows, "Użyj przedmiotu", pl.shooter.engine.input.GameAction.USE_ITEM);
        addRow(rows, "Następny przedmiot", pl.shooter.engine.input.GameAction.ITEM_NEXT);
        addRow(rows, "Poprzednia broń", pl.shooter.engine.input.GameAction.WEAPON_PREV);
        addRow(rows, "Następna broń", pl.shooter.engine.input.GameAction.WEAPON_NEXT);
        addRow(rows, "Detonacja", pl.shooter.engine.input.GameAction.DETONATE);
        addRow(rows, "Szybki zapis", pl.shooter.engine.input.GameAction.QUICK_SAVE);
        addRow(rows, "Szybki odczyt", pl.shooter.engine.input.GameAction.QUICK_LOAD);
        addRow(rows, "Pauza / menu", pl.shooter.engine.input.GameAction.PAUSE);
        addRow(rows, "Pomoc", pl.shooter.engine.input.GameAction.HELP);
        return new pl.shooter.engine.events.HelpEvent("STEROWANIE", rows, "F1 / ESC — zamknij");
    }

    private void addRow(java.util.List<String[]> rows, String label, pl.shooter.engine.input.GameAction action) {
        rows.add(new String[]{ControlsLegend.keys(inputMapper, action), label});
    }

    @Override
    public void update(float deltaTime) {
        // Retrieve dialogue system to check pause state
        pl.shooter.engine.ecs.systems.DialogueSystem dialogueSystem = null;
        for (pl.shooter.engine.ecs.GameSystem system : context.engine.getSystems()) {
            if (system instanceof pl.shooter.engine.ecs.systems.DialogueSystem) {
                dialogueSystem = (pl.shooter.engine.ecs.systems.DialogueSystem) system;
                break;
            }
        }

        // Controls-help overlay: F1 toggles it; while open, ESC (PAUSE) closes it instead of
        // opening the pause menu. Handled before the PAUSE block so ESC is consumed here.
        boolean helpConsumedInput = false;
        if (!isGameOver && !awaitingSummaryContinue && (dialogueSystem == null || !dialogueSystem.isPaused())) {
            if (inputMapper.isJustPressed(pl.shooter.engine.input.GameAction.HELP)) {
                setHelpOpen(!helpOpen);
                helpConsumedInput = true;
            } else if (helpOpen && inputMapper.isJustPressed(pl.shooter.engine.input.GameAction.PAUSE)) {
                setHelpOpen(false);
                helpConsumedInput = true;
            }
        }

        if (!helpConsumedInput && inputMapper.isJustPressed(pl.shooter.engine.input.GameAction.PAUSE) && !isGameOver && (dialogueSystem == null || !dialogueSystem.isPaused())) {
            pl.shooter.engine.utils.CursorUtils.showSystemCursor();
            gsm.push(new PauseState(gsm));
            return;
        }

        // Quick Save
        if (inputMapper.isJustPressed(pl.shooter.engine.input.GameAction.QUICK_SAVE) && !isGameOver) {
            context.saveService.saveGame("quicksave", mapPath);
            context.eventBus.publish(new MessageEvent("GAME SAVED", 2.0f));
        }

        // Quick Load
        if (inputMapper.isJustPressed(pl.shooter.engine.input.GameAction.QUICK_LOAD) && !isGameOver) {
            pl.shooter.engine.save.SaveSnapshot state = context.saveService.loadGameState("quicksave");
            if (state != null) {
                if (state.mapId != null && !state.mapId.equals(mapPath)) {
                    logger.info("Loading save from different map: {} -> {}", mapPath, state.mapId);
                    gsm.setAbsoluteState(new LoadingState(gsm, state.mapId, state));
                    return; // Stop update cycle for disposed state
                } else {
                    context.saveService.restoreGameState(state);
                    context.eventBus.publish(new MessageEvent("GAME LOADED", 2.0f));
                }
            } else {
                context.eventBus.publish(new MessageEvent("NO SAVE FOUND", 2.0f));
            }
        }

        context.engine.update(deltaTime);

        // End-of-map summary is showing: wait for the player to continue, then transition.
        if (awaitingSummaryContinue) {
            if (inputMapper.isJustPressed(pl.shooter.engine.input.GameAction.RESTART)) {
                captureSessionScore(); // keep score across the map transition
                if (summaryNextMap != null) {
                    gsm.setAbsoluteState(new LoadingState(gsm, summaryNextMap));
                } else {
                    gsm.resetSession(); // whole run finished → back to menu, fresh session next time
                    gsm.setAbsoluteState(new MenuState(gsm));
                }
            }
            return;
        }

        if (isGameOver) {
            pl.shooter.engine.utils.CursorUtils.showSystemCursor();
            if (inputMapper.isJustPressed(pl.shooter.engine.input.GameAction.RESTART)) {
                gsm.resetSession(); // game over → restart is a fresh run: reset session score
                gsm.setAbsoluteState(new LoadingState(gsm, mapPath));
                return;
            }
            if (inputMapper.isJustPressed(pl.shooter.engine.input.GameAction.PAUSE)) {
                gsm.setAbsoluteState(new MenuState(gsm));
                return;
            }
        }
        
        checkGameOver();
    }

    @Override public void render() {}

    @Override public void resize(int width, int height) {
        if (uiViewport != null) uiViewport.update(width, height, true);
        if (context.engine != null) context.engine.resize(width, height);
    }
    @Override public void dispose() {
        pl.shooter.engine.utils.CursorUtils.showSystemCursor();
        if (context.engine != null) context.engine.dispose();
        if (context.assetService != null) context.assetService.dispose();
        if (context.audioService != null) context.audioService.dispose();
        if (spriteBatch != null) spriteBatch.dispose();
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (context.renderingConfig != null && context.renderingConfig.getUi().useCustomCursor) {
            Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
        }
    }
}
