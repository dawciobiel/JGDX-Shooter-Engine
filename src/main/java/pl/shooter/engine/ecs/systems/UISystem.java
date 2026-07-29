package pl.shooter.engine.ecs.systems;

import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.models.RenderingConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.AimProfileComponent;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.InventoryComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.PlayerStatsComponent;
import pl.shooter.engine.ecs.components.ScoreComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.hud.HUDLayoutManager;
import pl.shooter.engine.narrative.ui.DialogueRenderer;
import pl.shooter.engine.narrative.ui.DialogueUIStyle;

/**
 * Handles UI rendering and heads-up display.
 */
public class UISystem extends GameSystem {
    private final AssetService assetService;
    private final SpriteBatch batch;
    private final ShapeRenderer shapeRenderer;
    private final RenderingConfig renderingConfig;
    private final pl.shooter.engine.events.EventBus eventBus;
    private final Viewport viewport;
    private final BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();
    
    private final DialogueRenderer dialogueRenderer;
    private final HUDLayoutManager hudLayoutManager;
    
    private String activeMessage;
    private float messageTimer;
    private boolean showMessageBackdrop; // dim the screen behind persistent messages (summary/game-over)
    private pl.shooter.engine.events.HelpEvent helpModel; // controls-help overlay model; null/rows==null = hidden
    private Texture cachedWeaponIcon;
    private String lastWeaponId;
    private Texture cachedCrosshair;
    private String lastCrosshairProfile;
    private boolean useNewHUDSystem = true;

    public UISystem(EntityManager entityManager, AssetService assetService, SpriteBatch batch, ShapeRenderer shapeRenderer, RenderingConfig renderingConfig, pl.shooter.engine.events.EventBus eventBus, pl.shooter.engine.ecs.systems.DialogueSystem dialogueSystem, pl.shooter.engine.narrative.I18nService i18nService) {
        super(entityManager);
        this.assetService = assetService;
        this.batch = batch;
        this.shapeRenderer = shapeRenderer;
        this.renderingConfig = renderingConfig;
        this.eventBus = eventBus;
        this.viewport = new FitViewport(renderingConfig.getWidth(), renderingConfig.getHeight());
        
        String fontPath = (renderingConfig != null && renderingConfig.getUi().dialogueFontPath != null) 
                          ? renderingConfig.getUi().dialogueFontPath 
                          : "data/fonts/Noto_Sans/static/NotoSans-Regular.ttf";
        
        com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator generator = new com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator(Gdx.files.internal("assets/" + fontPath));
        com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter parameter = new com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = 19;
        parameter.characters = com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.DEFAULT_CHARS + "ąĄćĆęĘłŁńŃóÓśŚźŹżŻ";
        this.font = generator.generateFont(parameter);
        generator.dispose();
        
        this.dialogueRenderer = new DialogueRenderer(dialogueSystem, i18nService, assetService, new DialogueUIStyle(), renderingConfig);
        
        // Initialize HUD Layout Manager
        this.hudLayoutManager = new HUDLayoutManager(entityManager, assetService);
        
        eventBus.subscribe(pl.shooter.engine.events.MessageEvent.class, event -> {
            this.activeMessage = event.text;
            this.messageTimer = event.duration;
            // Dim the screen behind persistent messages (end-of-map summary, game over) — not the
            // short transient ones (saved / loaded / multi-kill).
            this.showMessageBackdrop = event.duration > 100f;
            // Update HUD manager with message
            if (hudLayoutManager != null) {
                hudLayoutManager.setGlobalValue("message", event.text);
            }
        });

        eventBus.subscribe(pl.shooter.engine.events.HelpEvent.class, event -> this.helpModel = event);
    }
    
    /**
     * Load HUD layout for a specific map.
     * Call this when loading a new map.
     */
    public void loadHUDLayout(String mapPath) {
        if (hudLayoutManager != null) {
            hudLayoutManager.loadLayout(mapPath);
            System.out.println("HUD layout loaded for map: " + mapPath + ", using fallback: " + hudLayoutManager.isUsingFallback());
        }
    }
    
    /**
     * Enable or disable the new HUD system.
     * Use this for testing or fallback to old system.
     */
    public void setUseNewHUDSystem(boolean use) {
        this.useNewHUDSystem = use;
    }
    
    /**
     * Check if new HUD system is being used.
     */
    public boolean isUsingNewHUDSystem() {
        return useNewHUDSystem && hudLayoutManager != null && hudLayoutManager.isInitialized();
    }

    @Override
    public void update(float deltaTime) {
        if (messageTimer > 0) {
            messageTimer -= deltaTime;
            if (messageTimer <= 0) {
                activeMessage = null;
                showMessageBackdrop = false;
                if (hudLayoutManager != null) {
                    hudLayoutManager.setGlobalValue("message", null);
                }
            }
        }

        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class);
        if (players.isEmpty()) return;

        Entity player = players.getFirst();
        HealthComponent health = entityManager.getComponent(player, HealthComponent.class);
        ScoreComponent score = entityManager.getComponent(player, ScoreComponent.class);
        PlayerStatsComponent stats = entityManager.getComponent(player, PlayerStatsComponent.class);
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        WeaponComponent weapon = (inv != null) ? inv.getActiveWeapon() : null;
        AimProfileComponent aim = entityManager.getComponent(player, AimProfileComponent.class);
        
        // Use new HUD system if enabled and initialized
        if (useNewHUDSystem && hudLayoutManager != null && hudLayoutManager.isInitialized()) {
            renderNewHUD(player, deltaTime);
            return;
        }
        
        // Fallback to old HUD system
        renderOldHUD(player, health, score, stats, weapon, inv, aim, deltaTime);
    }
    
    private void renderNewHUD(Entity player, float deltaTime) {
        // Update weapon icon cache (still needed for crosshair)
        updateWeaponIconCache(player);
        updateCrosshairCache(player);
        
        viewport.apply();

        // Dim the whole screen behind a persistent message (summary / game over) so the text pops.
        // Appearance (enabled / colour / opacity) is configurable via the HUD layout, per map.
        if (showMessageBackdrop) {
            var backdrop = hudLayoutManager.getMessageBackdrop();
            if (backdrop.enabled) {
                com.badlogic.gdx.graphics.Color c = com.badlogic.gdx.graphics.Color.valueOf(backdrop.color);
                com.badlogic.gdx.Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
                com.badlogic.gdx.Gdx.gl.glBlendFunc(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA,
                        com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA);
                shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
                shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
                shapeRenderer.setColor(c.r, c.g, c.b, backdrop.opacity);
                shapeRenderer.rect(0, 0, viewport.getWorldWidth(), viewport.getWorldHeight());
                shapeRenderer.end();
                com.badlogic.gdx.Gdx.gl.glDisable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
            }
        }

        // Render HUD using new layout manager
        hudLayoutManager.render(batch, font, shapeRenderer, viewport.getWorldWidth(), viewport.getWorldHeight());
        
        // Render crosshair separately (still using old system)
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        if (cachedCrosshair != null) {
            renderCrosshair();
        }
        batch.end();
        
        // Render dialogue
        dialogueRenderer.render(batch, shapeRenderer, viewport);

        renderHelpOverlay();
    }

    /** Draws the controls-help overlay: dim + centred two-column table (bold yellow keys | actions). */
    private void renderHelpOverlay() {
        if (helpModel == null || helpModel.rows == null) return;

        float vw = viewport.getWorldWidth();
        float vh = viewport.getWorldHeight();
        java.util.List<String[]> rows = helpModel.rows;

        // Dim (reuses the summary backdrop config).
        var backdrop = hudLayoutManager.getMessageBackdrop();
        Color dimC = backdrop.enabled ? Color.valueOf(backdrop.color) : Color.BLACK;
        float opacity = backdrop.enabled ? backdrop.opacity : 0.6f;
        com.badlogic.gdx.Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
        com.badlogic.gdx.Gdx.gl.glBlendFunc(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(dimC.r, dimC.g, dimC.b, opacity);
        shapeRenderer.rect(0, 0, vw, vh);
        shapeRenderer.end();
        com.badlogic.gdx.Gdx.gl.glDisable(com.badlogic.gdx.graphics.GL20.GL_BLEND);

        // Measure columns at scale 1, then auto-fit to the screen.
        font.getData().setScale(1f);
        float keyColW = 0f, actColW = 0f;
        for (String[] r : rows) {
            layout.setText(font, r[0]); keyColW = Math.max(keyColW, layout.width);
            layout.setText(font, r[1]); actColW = Math.max(actColW, layout.width);
        }
        float lineH = font.getLineHeight();
        float gap = lineH;
        boolean hasTitle = helpModel.title != null;
        boolean hasFooter = helpModel.footer != null;
        int extra = (hasTitle ? 2 : 0) + (hasFooter ? 2 : 0);
        float blockW = keyColW + gap + actColW;
        float blockH = (rows.size() + extra) * lineH;

        float scale = 1f;
        if (blockH > vh * 0.9f) scale = Math.min(scale, vh * 0.9f / blockH);
        if (blockW > vw * 0.9f) scale = Math.min(scale, vw * 0.9f / blockW);
        if (scale != 1f) {
            font.getData().setScale(scale);
            keyColW *= scale; actColW *= scale; gap *= scale; lineH *= scale; blockW *= scale; blockH *= scale;
        }

        float x = (vw - blockW) / 2f;
        float y = (vh + blockH) / 2f;

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();

        if (hasTitle) {
            layout.setText(font, helpModel.title);
            font.setColor(Color.YELLOW);
            drawBold(helpModel.title, (vw - layout.width) / 2f, y, scale);
            y -= lineH * 2f;
        }

        for (int i = 0; i < rows.size(); i++) {
            String[] r = rows.get(i);
            if (i == 0) {
                // Header row: both columns in a single colour.
                font.setColor(Color.SKY);
                drawBold(r[0], x, y, scale);
                drawBold(r[1], x + keyColW + gap, y, scale);
            } else {
                font.setColor(Color.YELLOW);
                drawBold(r[0], x, y, scale);                  // keys column (bold, yellow)
                font.setColor(Color.WHITE);
                font.draw(batch, r[1], x + keyColW + gap, y); // action column
            }
            y -= lineH;
        }

        if (hasFooter) {
            y -= lineH;
            layout.setText(font, helpModel.footer);
            font.setColor(Color.LIGHT_GRAY);
            font.draw(batch, helpModel.footer, (vw - layout.width) / 2f, y);
        }

        font.getData().setScale(1f);
        font.setColor(Color.WHITE);
        batch.end();
    }

    /** Faux-bold (the font has no bold face): draw twice with a small horizontal offset. */
    private void drawBold(String text, float x, float y, float scale) {
        font.draw(batch, text, x, y);
        font.draw(batch, text, x + Math.max(0.6f, scale), y);
    }
    
    private void renderOldHUD(Entity player, HealthComponent health, ScoreComponent score, 
                             PlayerStatsComponent stats, WeaponComponent weapon, InventoryComponent inv,
                             AimProfileComponent aim, float deltaTime) {
        // Old HUD rendering logic (keep for backwards compatibility)
        updateWeaponIconCache(player);
        updateCrosshairCache(player);

        viewport.apply();
        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        renderHUDBackgrounds(health);
        shapeRenderer.end();

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        renderHUDText(player, health, score, stats, weapon, inv);
        
        // RENDER CROSSHAIR
        if (cachedCrosshair != null) {
            renderCrosshair();
        }
        batch.end();

        dialogueRenderer.render(batch, shapeRenderer, viewport);
    }
    
    private void updateWeaponIconCache(Entity player) {
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        WeaponComponent weapon = (inv != null) ? inv.getActiveWeapon() : null;
        
        if (weapon != null && (lastWeaponId == null || !lastWeaponId.equals(weapon.id))) {
            lastWeaponId = weapon.id;
            String resolvedIcon = null;
            if (weapon.iconPath != null) {
                resolvedIcon = weapon.iconPath.contains("assets/") ? weapon.iconPath : assetService.resolveUIAsset(weapon.iconPath);
                if (resolvedIcon == null) {
                    resolvedIcon = assetService.resolveUIAsset("icons/" + weapon.iconPath);
                }
            }
            
            if (resolvedIcon != null) {
                cachedWeaponIcon = assetService.getTexture(resolvedIcon);
            } else if (renderingConfig != null) {
                String resolvedDefault = assetService.resolveUIAsset(renderingConfig.getUi().defaultWeaponIconPath);
                cachedWeaponIcon = assetService.getTexture(resolvedDefault);
            }
        }
    }
    
    private void updateCrosshairCache(Entity player) {
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        WeaponComponent weapon = (inv != null) ? inv.getActiveWeapon() : null;
        AimProfileComponent aim = entityManager.getComponent(player, AimProfileComponent.class);
        
        if (renderingConfig != null) {
            String path = null;
            
            // 1. Check weapon-specific crosshair
            if (weapon != null && weapon.crosshairPath != null && !weapon.crosshairPath.isEmpty()) {
                path = weapon.crosshairPath;
            } 
            // 2. Check AimProfileComponent (fallback)
            else if (aim != null && !"default".equals(aim.profile)) {
                path = renderingConfig.getUi().crosshairMap.getOrDefault(aim.profile, renderingConfig.getUi().defaultCrosshair);
            }
            // 3. Absolute default
            else {
                path = renderingConfig.getUi().defaultCrosshair;
            }

            if (lastCrosshairProfile == null || !lastCrosshairProfile.equals(path)) {
                lastCrosshairProfile = path;
                String fullPath = assetService.resolveUIAsset(path);
                if (fullPath != null) {
                    cachedCrosshair = assetService.getTexture(fullPath);
                }
            }
        }
    }

    private void renderHUDBackgrounds(HealthComponent health) {
        float vh = viewport.getWorldHeight();
        float scale = vh / 600f;
        
        if (health != null) {
            float healthPercent = MathUtils.clamp(health.hp / health.maxHp, 0f, 1f);
            shapeRenderer.setColor(Color.DARK_GRAY);
            shapeRenderer.rect(20 * scale, vh - 30 * scale, 150 * scale, 15 * scale);
            shapeRenderer.setColor(healthPercent > 0.3f ? Color.GREEN : Color.RED);
            shapeRenderer.rect(20 * scale, vh - 30 * scale, 150 * scale * healthPercent, 15 * scale);
        }
    }

    private void renderHUDText(Entity player, HealthComponent health, ScoreComponent score, PlayerStatsComponent stats, WeaponComponent weapon, InventoryComponent inv) {
        float vh = viewport.getWorldHeight();
        float vw = viewport.getWorldWidth();
        float scale = vh / 600f;

        // 1. HP
        if (health != null) {
            font.setColor(Color.WHITE);
            font.draw(batch, "HP: " + (int)health.hp, 25 * scale, vh - 23 * scale);
        }

        // 1b. Player stats (Top Left, under HP)
        if (stats != null) {
            font.setColor(Color.WHITE);
            font.draw(batch, "KILLS: " + stats.getKills() + "   DEATHS: " + stats.deaths, 25 * scale, vh - 50 * scale);
            font.draw(batch, "ACCURACY: " + Math.round(stats.getAccuracy() * 100f) + "%", 25 * scale, vh - 75 * scale);
        }

        // 2. Score & Wave (Top Right)
        if (score != null) {
            float rightOffset = 180 * scale;
            font.setColor(Color.GOLD);
            font.draw(batch, "SCORE: " + (int)score.score, vw - rightOffset, vh - 25 * scale);
            font.setColor(Color.RED);
            font.draw(batch, "WAVE: " + score.wave, vw - rightOffset, vh - 70 * scale);
        }

        // 3. Weapon & Ammo (Bottom Right)
        if (weapon != null) {
            float rightOffset = 220 * scale;
            float panelX = vw - rightOffset - 10 * scale;
            float panelY = 30 * scale;
            float panelW = 210 * scale;
            float panelH = 70 * scale;

            // Draw panel background
            batch.end();
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            
            Color bgColor = Color.valueOf(renderingConfig.getUi().hudBackgroundColor);
            shapeRenderer.setColor(bgColor);
            
            shapeRenderer.rect(panelX, panelY, panelW, panelH);
            float iconPanelX = vw - rightOffset - 75 * scale;
            float iconPanelY = 35 * scale;
            float iconPanelSize = 58 * scale;
            shapeRenderer.rect(iconPanelX, iconPanelY, iconPanelSize, iconPanelSize);
            
            shapeRenderer.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
            batch.begin();

            font.setColor(Color.CYAN);
            font.draw(batch, weapon.name, vw - rightOffset, 80 * scale);
            
            // Nothing to report for a weapon that spends nothing: a blade would otherwise read
            // "AMMO: 0 / 0" and look like an empty, unusable weapon rather than one that never runs out.
            if (weapon.consumesAmmo) {
                int reserve = (inv != null && weapon.ammoId != null) ? inv.getAmmoCount(weapon.ammoId) : 0;
                String ammoText = weapon.magazineAmmo + " / " + reserve;
                font.setColor(Color.WHITE);
                font.draw(batch, "AMMO: " + ammoText, vw - rightOffset, 55 * scale);
            }

            if (cachedWeaponIcon != null) {
                float maxIconSize = 50 * scale; 
                float aspect = (float) cachedWeaponIcon.getWidth() / cachedWeaponIcon.getHeight();
                float drawHeight = maxIconSize;
                float drawWidth = maxIconSize * aspect;
                if (drawWidth > maxIconSize) {
                    drawWidth = maxIconSize;
                    drawHeight = maxIconSize / aspect;
                }
                batch.draw(cachedWeaponIcon, iconPanelX + (iconPanelSize - drawWidth) / 2, iconPanelY + (iconPanelSize - drawHeight) / 2, drawWidth, drawHeight);
            }
        }

        // 4. Center Messages
        if (activeMessage != null) {
            layout.setText(font, activeMessage);
            font.setColor(Color.YELLOW);
            font.draw(batch, activeMessage, (vw - layout.width) / 2f, vh * 0.75f);
            font.setColor(Color.WHITE);
        }
    }

    private void renderCrosshair() {
        float vh = viewport.getWorldHeight();
        float vw = viewport.getWorldWidth();
        float scale = vh / 600f;
        float size = renderingConfig.getUi().crosshairSize * scale;
        
        Vector3 mousePos = new Vector3(Gdx.input.getX(), Gdx.input.getY(), 0);
        viewport.unproject(mousePos);
        
        batch.setColor(Color.valueOf(renderingConfig.getUi().crosshairColor));
        batch.draw(cachedCrosshair, mousePos.x - size/2, mousePos.y - size/2, size, size);
        batch.setColor(Color.WHITE);
    }

    @Override public void resize(int width, int height) { viewport.update(width, height, true); }
    @Override public void dispose() { 
        font.dispose(); 
        dialogueRenderer.dispose();
    }
}
