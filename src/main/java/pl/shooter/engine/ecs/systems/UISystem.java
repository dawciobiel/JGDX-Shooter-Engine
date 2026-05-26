package pl.shooter.engine.ecs.systems;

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
import pl.shooter.engine.Engine;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.models.RenderingConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.MessageEvent;

import java.util.List;

/**
 * Handles HUD and Cursor rendering.
 */
public class UISystem extends GameSystem {
    private final SpriteBatch batch;
    private final ShapeRenderer shapeRenderer;
    private final BitmapFont font;
    private final Viewport viewport;
    private final AssetService assetService;
    private final Vector3 mouseBuffer = new Vector3();
    private final GlyphLayout layout = new GlyphLayout();
    
    private RenderingConfig renderingConfig;
    private EngineConfig engineConfig;
    private String lastWeaponId = null;
    private Texture cachedWeaponIcon = null;
    private Texture cachedCrosshair = null;
    private String lastProfile = null;

    private String activeMessage = null;
    private float messageTimer = 0;

    public UISystem(EntityManager entityManager, AssetService assetService, SpriteBatch batch, ShapeRenderer shapeRenderer) {
        super(entityManager);
        this.batch = batch;
        this.shapeRenderer = shapeRenderer;
        this.font = new BitmapFont();
        this.font.getData().setScale(1.1f);
        this.assetService = assetService;
        this.viewport = new FitViewport(800, 600);
    }

    public void init(Engine engine, EngineConfig engineConfig) {
        this.engineConfig = engineConfig;
        EventBus eventBus = engine.getEventBus();
        if (eventBus != null) {
            eventBus.subscribe(MessageEvent.class, event -> {
                this.activeMessage = event.text;
                this.messageTimer = event.duration;
            });
        }
    }

    public void setRenderingConfig(RenderingConfig config) {
        this.renderingConfig = config;
        this.viewport.setWorldSize(config.getWidth(), config.getHeight());
        
        // Dynamic font scaling based on resolution (base 1080p)
        float scale = config.getHeight() / 720f;
        this.font.getData().setScale(Math.max(1.1f, scale));

        if (config.getUi().useCustomCursor) {
            String resolved = assetService.resolveUIAsset(config.getUi().cursorImagePath);
            if (resolved != null) assetService.loadTexture(resolved);
        }
        if (config.getUi().defaultWeaponIconPath != null) {
            String resolved = assetService.resolveUIAsset(config.getUi().defaultWeaponIconPath);
            if (resolved != null) assetService.loadTexture(resolved);
        }
    }

    @Override
    public void update(float deltaTime) {
        viewport.apply();

        if (messageTimer > 0) {
            messageTimer -= deltaTime;
            if (messageTimer <= 0) activeMessage = null;
        }

        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class);
        if (players.isEmpty()) return;

        Entity player = players.getFirst();
        HealthComponent health = entityManager.getComponent(player, HealthComponent.class);
        ScoreComponent score = entityManager.getComponent(player, ScoreComponent.class);
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        WeaponComponent weapon = entityManager.getComponent(player, WeaponComponent.class);
        AimProfileComponent aim = entityManager.getComponent(player, AimProfileComponent.class);
        
        // Update Weapon Icon Cache
        if (weapon != null && (lastWeaponId == null || !lastWeaponId.equals(weapon.id))) {
            lastWeaponId = weapon.id;
            cachedWeaponIcon = null;
            if (weapon.iconPath != null) {
                // If it's a relative path, resolve it. If it contains icons/ it might be already resolved or partial.
                String resolvedIcon = weapon.iconPath.contains("assets/") ? weapon.iconPath : assetService.resolveUIAsset(weapon.iconPath);
                if (resolvedIcon == null && !weapon.iconPath.startsWith("icons/")) {
                    resolvedIcon = assetService.resolveUIAsset("icons/" + weapon.iconPath);
                }
                if (resolvedIcon != null) {
                    cachedWeaponIcon = assetService.getTexture(resolvedIcon);
                }
            }
            if (cachedWeaponIcon == null && renderingConfig != null) {
                String resolvedDefault = assetService.resolveUIAsset(renderingConfig.getUi().defaultWeaponIconPath);
                cachedWeaponIcon = assetService.getTexture(resolvedDefault);
            }
        }

        // Update Crosshair Cache
        if (renderingConfig != null) {
            String profile = (aim != null) ? aim.profile : "default";
            if (lastProfile == null || !lastProfile.equals(profile)) {
                lastProfile = profile;
                String relativePath = renderingConfig.getUi().crosshairMap.getOrDefault(profile, renderingConfig.getUi().defaultCrosshair);
                String fullPath = assetService.resolveUIAsset(relativePath);
                if (fullPath != null) {
                    cachedCrosshair = assetService.getTexture(fullPath);
                }
            }
        }

        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        renderHUDBackgrounds(health);
        shapeRenderer.end();

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        renderHUDText(health, score, weapon, inv);
        
        // RENDER CROSSHAIR
        if (cachedCrosshair != null) {
            renderCrosshair();
        }

        // RENDER CUSTOM CURSOR (If different from crosshair or always visible)
        if (renderingConfig != null && renderingConfig.getUi().useCustomCursor && cachedCrosshair == null) {
            renderCursor();
        }

        // RENDER DEBUG INFO (FPS)
        if (engineConfig != null && engineConfig.debug.showFps) {
            renderDebugInfo();
        }
        
        batch.end();
    }

    private void renderDebugInfo() {
        font.setColor(Color.YELLOW);
        font.draw(batch, "FPS: " + Gdx.graphics.getFramesPerSecond(), 20, viewport.getWorldHeight() - 20);
        font.setColor(Color.WHITE);
    }

    private void renderCrosshair() {
        float mx = Gdx.input.getX();
        float my = Gdx.input.getY();
        mouseBuffer.set(mx, my, 0);
        viewport.unproject(mouseBuffer);
        
        float size = renderingConfig.getUi().crosshairSize;
        Color oldColor = batch.getColor().cpy();
        try {
            batch.setColor(Color.valueOf(renderingConfig.getUi().crosshairColor));
        } catch (Exception e) {
            batch.setColor(Color.WHITE);
        }
        batch.draw(cachedCrosshair, mouseBuffer.x - size/2, mouseBuffer.y - size/2, size, size);
        batch.setColor(oldColor);
    }

    private void renderCursor() {
        String path = assetService.resolveUIAsset(renderingConfig.getUi().cursorImagePath);
        Texture cursorTex = assetService.getTexture(path);
        if (cursorTex != null) {
            float mx = Gdx.input.getX();
            float my = Gdx.input.getY();
            mouseBuffer.set(mx, my, 0);
            viewport.unproject(mouseBuffer);
            
            float size = renderingConfig.getUi().cursorSize;
            batch.draw(cursorTex, mouseBuffer.x - size/2, mouseBuffer.y - size/2, size, size);
        }
    }

    private void renderHUDBackgrounds(HealthComponent health) {
        float scale = viewport.getWorldHeight() / 600f;
        float hx = 20 * scale, hy = viewport.getWorldHeight() - 40 * scale, hw = 200 * scale, hh = 20 * scale;
        
        shapeRenderer.setColor(Color.BLACK);
        shapeRenderer.rect(hx - 2, hy - 2, hw + 4, hh + 4);
        shapeRenderer.setColor(Color.DARK_GRAY);
        shapeRenderer.rect(hx, hy, hw, hh);
        if (health != null) {
            float healthPercent = MathUtils.clamp(health.hp / health.maxHp, 0, 1);
            shapeRenderer.setColor(healthPercent < 0.3f ? Color.RED : (healthPercent < 0.6f ? Color.YELLOW : Color.GREEN));
            shapeRenderer.rect(hx, hy, hw * healthPercent, hh);
        }
    }

    private void renderHUDText(HealthComponent health, ScoreComponent score, WeaponComponent weapon, InventoryComponent inv) {
        float vh = viewport.getWorldHeight();
        float vw = viewport.getWorldWidth();
        float scale = vh / 600f;

        // 1. HP
        if (health != null) {
            font.setColor(Color.WHITE);
            font.draw(batch, "HP: " + (int)health.hp, 25 * scale, vh - 23 * scale);
        }

        // 2. Score & Kills (Top Right)
        if (score != null) {
            float rightOffset = 220 * scale;
            font.setColor(Color.GOLD);
            font.draw(batch, "SCORE: " + score.score, vw - rightOffset, vh - 20 * scale);
            font.setColor(Color.WHITE);
            font.draw(batch, "KILLS: " + score.kills, vw - rightOffset, vh - 45 * scale);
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
            
            // Ammo text panel
            shapeRenderer.rect(panelX, panelY, panelW, panelH);
            // Weapon icon panel
            float iconPanelX = vw - rightOffset - 75 * scale;
            float iconPanelY = 35 * scale;
            float iconPanelSize = 58 * scale;
            shapeRenderer.rect(iconPanelX, iconPanelY, iconPanelSize, iconPanelSize);
            
            shapeRenderer.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
            batch.begin();

            font.setColor(Color.CYAN);
            font.draw(batch, weapon.name, vw - rightOffset, 80 * scale);
            
            String ammoText;
            if (weapon.magazineSize > 0) {
                int reserve = (inv != null && weapon.activeAmmoId != null) ? inv.getAmmoCount(weapon.activeAmmoId) : 0;
                ammoText = weapon.magazineAmmo + " / " + reserve;
            } else {
                ammoText = "---";
            }
            font.setColor(Color.WHITE);
            font.draw(batch, "AMMO: " + ammoText, vw - rightOffset, 55 * scale);

            if (cachedWeaponIcon != null) {
                // Max size based on panel size (58*scale) with some padding
                float maxIconSize = 50 * scale; 
                float aspect = (float) cachedWeaponIcon.getWidth() / cachedWeaponIcon.getHeight();
                
                float drawHeight = maxIconSize;
                float drawWidth = maxIconSize * aspect;
                
                // If the icon is wider than panel, limit by width instead
                if (drawWidth > maxIconSize) {
                    drawWidth = maxIconSize;
                    drawHeight = maxIconSize / aspect;
                }
                
                batch.draw(cachedWeaponIcon, iconPanelX + (iconPanelSize - drawWidth) / 2, iconPanelY + (iconPanelSize - drawHeight) / 2, drawWidth, drawHeight);
            }
        }

        // 4. Center Messages (Multi-kills, etc.)
        if (activeMessage != null) {
            layout.setText(font, activeMessage);
            font.setColor(Color.YELLOW);
            font.draw(batch, activeMessage, (vw - layout.width) / 2f, vh * 0.75f);
            font.setColor(Color.WHITE);
        }
    }

    @Override public void resize(int width, int height) { viewport.update(width, height, true); }
    @Override public void dispose() { font.dispose(); }
}
