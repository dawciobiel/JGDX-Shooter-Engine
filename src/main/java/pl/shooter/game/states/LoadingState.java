package pl.shooter.game.states;

import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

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
import pl.shooter.engine.state.GameState;
import pl.shooter.engine.state.GameStateManager;
import pl.shooter.engine.world.MapData;
import pl.shooter.engine.world.MapService;

/**
 * Professional Loading State with Asset Error Reporting.
 */
public class LoadingState extends GameState {
    private final String mapPath;
    private final pl.shooter.engine.save.SaveSnapshot snapshotToLoad;
    private final Stage stage;
    private final Skin skin;
    private ProgressBar progressBar;
    private Label statusLabel;
    private Label mapNameLabel;
    private Label mapDescriptionLabel;
    private Table errorTable;
    
    private final ConfigService configService;
    private final EngineConfig engineConfig;
    private final RenderingConfig renderingConfig;
    private final GameplayConfig gameplayConfig;
    private final InputConfig defaultInputConfig;
    private final InputConfig userInputConfig;
    private PlayerConfig playerConfig;

    private AssetService assetService;
    private AudioService audioService;
    private MapService mapService;
    private MapData mapData;
    private Engine engine;
    private PrefabService prefabService;
    private EntityFactory entityFactory;
    
    private boolean loadStarted = false;
    private float minLoadTimer = 0;
    private static final float MIN_LOAD_TIME = 0.8f;

    public LoadingState(GameStateManager gsm, String mapPath) {
        this(gsm, mapPath, null);
    }

    public LoadingState(GameStateManager gsm, String mapPath, pl.shooter.engine.save.SaveSnapshot snapshot) {
        super(gsm);
        this.mapPath = mapPath;
        this.snapshotToLoad = snapshot;
        this.configService = new ConfigService();
        this.engineConfig = configService.getEngineConfig();
        this.renderingConfig = configService.getRenderingConfig();
        this.gameplayConfig = configService.getGameplayConfig();
        this.defaultInputConfig = configService.getDefaultInputConfig();
        this.userInputConfig = configService.getUserInputConfig();
        this.playerConfig = configService.loadAssetConfig("assets/data/configs/session.toml", PlayerConfig.class);
        if (this.playerConfig == null) this.playerConfig = new PlayerConfig();

        this.stage = new Stage(new FitViewport(renderingConfig.getWidth(), renderingConfig.getHeight()));
        this.skin = createLoadingSkin();
        initUI();
    }

    private Skin createLoadingSkin() {
        Skin newSkin = new Skin();
        BitmapFont font = createFont();
        newSkin.add("default", font);
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        newSkin.add("white", new Texture(pixmap));

        ProgressBar.ProgressBarStyle barStyle = new ProgressBar.ProgressBarStyle();
        barStyle.background = newSkin.newDrawable("white", Color.DARK_GRAY);
        barStyle.knobBefore = newSkin.newDrawable("white", Color.GOLD);
        newSkin.add("default-horizontal", barStyle);

        Label.LabelStyle labelStyle = new Label.LabelStyle();
        labelStyle.font = font;
        labelStyle.fontColor = Color.WHITE;
        newSkin.add("default", labelStyle);
        
        Label.LabelStyle errorStyle = new Label.LabelStyle();
        errorStyle.font = font;
        errorStyle.fontColor = Color.RED;
        newSkin.add("error", errorStyle);

        return newSkin;
    }

    /**
     * The loading screen's font.
     * <p>
     * This used to be {@code new BitmapFont()} — libGDX's built-in 15 px bitmap Arial. Two problems
     * came with it. Raising the status line's size meant upscaling a fixed low-resolution bitmap on a
     * 1920x1080 virtual viewport, which gets soft fast; and the built-in font has no glyphs for
     * Polish diacritics, so any ą/ę/ł reaching this screen — the error list interpolates whatever
     * paths failed — would have rendered as blanks.
     * <p>
     * Disposal is handled by {@code skin.dispose()} in {@link #dispose()}: a {@code Skin} disposes
     * the fonts registered in it.
     */
    private BitmapFont createFont() {
        String fontPath = (renderingConfig != null && renderingConfig.getUi().dialogueFontPath != null)
                          ? renderingConfig.getUi().dialogueFontPath
                          : pl.shooter.engine.graphics.FontFactory.DEFAULT_PATH;
        return pl.shooter.engine.graphics.FontFactory.generate(fontPath, 16);
    }

    private void initUI() {
        Table root = new Table();
        root.setFillParent(true);
        stage.addActor(root);

        Label title = new Label("LOADING...", skin);
        title.setFontScale(1.5f);
        root.add(title).padBottom(20).row();

        // Which map is loading, from its config.json. Filled in startLoading() rather than here,
        // because MapService needs services that do not exist yet in the constructor. That costs
        // nothing visually: ShooterGame calls gsm.update() before gsm.render(), so startLoading()
        // has already run by the time the first frame is drawn.
        mapNameLabel = new Label("", skin);
        mapNameLabel.setFontScale(1.4f);
        root.add(mapNameLabel).padBottom(6).row();

        mapDescriptionLabel = new Label("", skin);
        mapDescriptionLabel.setFontScale(1.0f);
        // Descriptions reach 193 characters (weather_rain_night_test), so wrapping is required, not
        // decorative — without it the longest one runs off both edges of the viewport.
        mapDescriptionLabel.setWrap(true);
        mapDescriptionLabel.setAlignment(com.badlogic.gdx.utils.Align.center);
        mapDescriptionLabel.setColor(0.75f, 0.75f, 0.8f, 1f);
        root.add(mapDescriptionLabel).width(900).padBottom(24).row();

        progressBar = new ProgressBar(0, 1, 0.01f, false, skin);
        root.add(progressBar).width(400).height(20).padBottom(10).row();

        statusLabel = new Label("Preparing engine...", skin);
        // 1.3 rather than the old 0.8, which put the one line that says what is actually happening
        // below the font's own size — roughly 12 px on a 1920x1080 viewport. Matches the secondary
        // text in MenuState, and stays clearly under the 1.5 title above it.
        statusLabel.setFontScale(1.3f);
        root.add(statusLabel).padBottom(20).row();
        
        errorTable = new Table();
        root.add(errorTable).growX();
    }

    private void startLoading() {
        this.engine = new Engine();
        this.assetService = new AssetService(engineConfig);
        this.audioService = new AudioService();
        this.prefabService = new PrefabService(configService);
        
        // Connect services and register builders
        this.configService.setAssetService(assetService);
        this.configService.registerBuilders(engineConfig, engine.getEntityManager(), prefabService);
        
        this.entityFactory = new EntityFactory(engine.getEntityManager(), configService, prefabService, assetService);
        this.mapService = new MapService(entityFactory, assetService, configService, prefabService);

        showMapDetails();

        this.mapData = mapService.loadMap(mapPath);
        
        // Eagerly preload all assets for the map and its entities
        pl.shooter.engine.assets.PreloadService.preloadMapAssets(mapData, assetService, audioService, prefabService);
        
        // Use RenderingConfig for UI cursor
        if (renderingConfig.getUi().useCustomCursor && renderingConfig.getUi().cursorImagePath != null) {
            String resolved = renderingConfig.getUi().cursorImagePath;
            if (resolved != null) assetService.loadTexture(resolved);
        }
        
        loadStarted = true;
    }

    /**
     * Names the map being loaded, and describes it, from {@code data/config.json}.
     * <p>
     * Reuses {@code MapService.getMapInfo}, which the map selection screen already uses for the same
     * two fields — rather than reading {@code config.json} a second time here. It is cheap (config
     * plus the {@code .tmx} header, cached) and independent of the actual load, so it runs before it.
     * <p>
     * The two fallbacks differ on purpose. An empty name is replaced by the map id, matching
     * {@code MenuState} and {@code getMapInfo}, because a loading screen with no title looks broken.
     * An empty description leaves the label empty instead of {@code MenuState}'s
     * {@code "(no description)"}: in a details panel that text tells you the field was checked, but
     * on a loading screen it is a line of noise about nothing.
     */
    private void showMapDetails() {
        try {
            pl.shooter.engine.world.MapInfo info = mapService.getMapInfo(mapPath);
            String name = (info.displayName != null && !info.displayName.isBlank())
                          ? info.displayName
                          : mapPath;
            mapNameLabel.setText(name);
            mapDescriptionLabel.setText(
                    (info.description != null && !info.description.isBlank()) ? info.description : "");
        } catch (Exception e) {
            // A broken config.json must not stop the map from loading — the labels are decoration,
            // and TiledMapLoader reports a genuinely unreadable map on its own. getMapInfo already
            // swallows and logs its own failures, so reaching here means something unforeseen.
            mapNameLabel.setText(mapPath);
            mapDescriptionLabel.setText("");
            pl.shooter.engine.logging.EngineLoggers.ENGINE.warn(
                    "Could not read the display details of map {}: {}", mapPath, e.toString(), e);
        }
    }

    @Override
    public void update(float deltaTime) {
        if (!loadStarted) {
            startLoading();
            return;
        }

        minLoadTimer += deltaTime;
        boolean assetsLoaded = assetService.update();
        progressBar.setValue(assetService.getProgress());

        List<String> errors = assetService.getLoadingErrors();
        if (!errors.isEmpty()) {
            updateErrorDisplay(errors);
            statusLabel.setText("MISSING ASSETS DETECTED!");
            statusLabel.setColor(Color.RED);
        }

        // If no errors and loading finished, proceed
        if (assetsLoaded && minLoadTimer >= MIN_LOAD_TIME && errors.isEmpty()) {
            pl.shooter.engine.save.SaveService saveService = new pl.shooter.engine.save.SaveService(
                engine.getEntityManager(), prefabService, mapService, configService
            );
            pl.shooter.engine.narrative.NarrativeService narrativeService = new pl.shooter.engine.narrative.NarrativeService(configService);
            narrativeService.initialize("pl", "assets/lang/pl.json", "assets/data/dialogues/test_dialogue.json");
            
            pl.shooter.engine.context.GameContext context = new pl.shooter.engine.context.GameContext(
                engine, engine.getEntityManager(), assetService, audioService, configService, 
                prefabService, entityFactory, mapService, engine.getEventBus(), saveService, narrativeService,
                engineConfig, renderingConfig, gameplayConfig, userInputConfig, defaultInputConfig, playerConfig
            );
            
            PlayState playState = new PlayState(gsm, mapPath, context, mapData, snapshotToLoad == null);
            if (snapshotToLoad != null) {
                saveService.restoreGameState(snapshotToLoad);
            }
            gsm.setState(playState);
        }
        
        stage.act(deltaTime);
    }

    /**
     * Lists the files that failed to load. This is the only place the game says which asset is
     * missing, so the lines have to be readable: the entries ran at font scale 0.7 — roughly 11 px on
     * the 1920x1080 virtual viewport — which made the one screen carrying actionable detail the
     * smallest text in the game. Entries are now 1.0 and the heading 1.2, keeping the heading larger
     * than the list the way 1.0-over-0.7 did.
     */
    private void updateErrorDisplay(List<String> errors) {
        errorTable.clear();
        Label errorTitle = new Label("ERROR: Failed to load some files:", skin, "error");
        errorTitle.setFontScale(1.2f);
        errorTable.add(errorTitle).padBottom(5).row();
        for (String error : errors) {
            Label errLabel = new Label(error, skin, "error");
            errLabel.setFontScale(1.0f);
            errorTable.add(errLabel).row();
        }
    }

    @Override public void render() {
        ScreenUtils.clear(0.05f, 0.05f, 0.1f, 1);
        stage.draw();
    }
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void dispose() { stage.dispose(); skin.dispose(); }
}
