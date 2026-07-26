package pl.shooter.game.states;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.models.RenderingConfig;
import pl.shooter.engine.state.GameState;
import pl.shooter.engine.state.GameStateManager;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.world.MapService;

import java.util.List;

/**
 * Main Menu Screen.
 * Updated to use MapService for map discovery.
 */
public class MenuState extends GameState {
    private final Stage stage;
    private final Skin skin;
    private final ConfigService configService;
    private final MapService mapService;
    private final RenderingConfig renderingConfig;
    private Label detailName;
    private Label detailDescription;
    private Label detailSize;

    public MenuState(GameStateManager gsm) {
        super(gsm);
        this.configService = new ConfigService();
        this.mapService = new MapService(null, null, configService, new PrefabService(configService));
        this.renderingConfig = configService.getRenderingConfig();

        pl.shooter.engine.utils.CursorUtils.showSystemCursor();
        this.stage = new Stage(new FitViewport(renderingConfig.getWidth(), renderingConfig.getHeight()));
        this.skin = createBasicSkin();
        Gdx.input.setInputProcessor(stage);
        initUI();
    }

    private Skin createBasicSkin() {
        Skin newSkin = new Skin();
        
        String fontPath = (renderingConfig != null && renderingConfig.getUi().dialogueFontPath != null)
                          ? renderingConfig.getUi().dialogueFontPath
                          : "data/fonts/Noto_Sans/static/NotoSans-Regular.ttf";
        
        com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator generator = 
            new com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator(Gdx.files.internal("assets/" + fontPath));
        com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter parameter = 
            new com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = 16;
        parameter.characters = com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.DEFAULT_CHARS + "ąĄćĆęĘłŁńŃóÓśŚźŹżŻ";
        BitmapFont font = generator.generateFont(parameter);
        generator.dispose();
        
        newSkin.add("default", font);

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        newSkin.add("white", new Texture(pixmap));

        TextButton.TextButtonStyle buttonStyle = new TextButton.TextButtonStyle();
        buttonStyle.up = newSkin.newDrawable("white", Color.DARK_GRAY);
        buttonStyle.down = newSkin.newDrawable("white", Color.GRAY);
        buttonStyle.over = newSkin.newDrawable("white", Color.LIGHT_GRAY);
        buttonStyle.font = newSkin.getFont("default");
        newSkin.add("default", buttonStyle);

        Label.LabelStyle labelStyle = new Label.LabelStyle();
        labelStyle.font = newSkin.getFont("default");
        labelStyle.fontColor = Color.YELLOW;
        newSkin.add("default", labelStyle);

        Label.LabelStyle cyanLabel = new Label.LabelStyle();
        cyanLabel.font = newSkin.getFont("default");
        cyanLabel.fontColor = Color.CYAN;
        newSkin.add("cyan", cyanLabel);

        Label.LabelStyle darkRedLabel = new Label.LabelStyle();
        darkRedLabel.font = newSkin.getFont("default");
        darkRedLabel.fontColor = new Color(0.8f, 0.1f, 0.1f, 1.0f);
        newSkin.add("dark_red", darkRedLabel);

        Label.LabelStyle whiteLabel = new Label.LabelStyle();
        whiteLabel.font = newSkin.getFont("default");
        whiteLabel.fontColor = Color.WHITE;
        newSkin.add("white", whiteLabel);

        ScrollPane.ScrollPaneStyle scrollStyle = new ScrollPane.ScrollPaneStyle();
        scrollStyle.background = newSkin.newDrawable("white", new Color(0.1f, 0.1f, 0.1f, 0.5f));
        newSkin.add("default", scrollStyle);

        return newSkin;
    }

    private void initUI() {
        Table root = new Table();
        root.setFillParent(true);
        stage.addActor(root);

        Label title = new Label("SHOOTER ENGINE", skin, "cyan");
        title.setFontScale(2.5f);
        root.add(title).padBottom(30).row();

        Label selectMapLabel = new Label("SELECT MAP:", skin, "dark_red");
        selectMapLabel.setFontScale(1.2f);
        root.add(selectMapLabel).padBottom(10).row();

        Table mapTable = new Table();
        List<String> maps = mapService.getAvailableMaps();
        
        for (String mapId : maps) {
            String displayName = mapId.toUpperCase().replace("_", " ");
            TextButton mapBtn = new TextButton(displayName, skin);
            mapBtn.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    gsm.resetSession(); // starting a new game: reset session score
                    gsm.setAbsoluteState(new LoadingState(gsm, mapId));
                }

                @Override
                public void enter(InputEvent event, float x, float y, int pointer, com.badlogic.gdx.scenes.scene2d.Actor fromActor) {
                    super.enter(event, x, y, pointer, fromActor);
                    if (pointer == -1) showMapDetails(mapId);
                }
            });
            mapTable.add(mapBtn).width(300).height(40).padBottom(5).row();
        }

        ScrollPane scroll = new ScrollPane(mapTable, skin);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        scroll.addListener(new ClickListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, com.badlogic.gdx.scenes.scene2d.Actor fromActor) {
                stage.setScrollFocus(scroll);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, com.badlogic.gdx.scenes.scene2d.Actor toActor) {
                if (stage.getScrollFocus() == scroll) {
                    stage.setScrollFocus(null);
                }
            }
        });

        Table detailsPanel = createDetailsPanel();

        Table columns = new Table();
        columns.add(scroll).width(360).height(500).top().padRight(20);
        columns.add(detailsPanel).width(380).height(500).top();
        root.add(columns).padBottom(20).row();

        if (!maps.isEmpty()) {
            showMapDetails(maps.get(0));
        }

        TextButton exitButton = new TextButton("EXIT", skin);
        exitButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                Gdx.app.exit();
            }
        });
        root.add(exitButton).width(200).height(50);
    }

    private Table createDetailsPanel() {
        Table panel = new Table();
        panel.background(skin.newDrawable("white", new Color(0.12f, 0.12f, 0.16f, 0.9f)));
        panel.pad(15);
        panel.top();

        Label header = new Label("MAP DETAILS", skin, "white");
        header.setFontScale(1.2f);
        panel.add(header).left().padBottom(15).row();

        detailName = new Label("", skin);
        detailName.setFontScale(1.3f);
        detailName.setWrap(true);
        detailName.setAlignment(com.badlogic.gdx.utils.Align.topLeft);
        panel.add(detailName).width(350).fillX().padBottom(12).row();

        detailSize = new Label("", skin, "white");
        detailSize.setColor(Color.WHITE);
        panel.add(detailSize).left().padBottom(12).row();

        detailDescription = new Label("", skin);
        detailDescription.setWrap(true);
        detailDescription.setColor(Color.WHITE);
        detailDescription.setAlignment(com.badlogic.gdx.utils.Align.topLeft);
        panel.add(detailDescription).width(350).grow().row();

        return panel;
    }

    private void showMapDetails(String mapId) {
        pl.shooter.engine.world.MapInfo info = mapService.getMapInfo(mapId);
        detailName.setText(info.displayName != null ? info.displayName : mapId);
        if (info.width > 0 && info.height > 0) {
            detailSize.setText("Size: " + info.width + " x " + info.height);
        } else {
            detailSize.setText("Size: unknown");
        }
        detailDescription.setText(info.description != null && !info.description.isBlank()
                ? info.description
                : "(no description)");
    }

    @Override
    public void update(float deltaTime) {
        stage.act(deltaTime);
    }

    @Override
    public void render() {
        ScreenUtils.clear(0.1f, 0.1f, 0.15f, 1);
        stage.draw();
        
        // Ensure cursor is visible
        if (Gdx.input.isCursorCatched()) {
            Gdx.input.setCursorCatched(false);
        }
        Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void dispose() {
        stage.dispose();
        skin.dispose();
    }
}
