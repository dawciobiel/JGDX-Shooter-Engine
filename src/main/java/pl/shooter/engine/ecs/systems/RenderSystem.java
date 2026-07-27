package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import pl.shooter.engine.ai.pathfinding.Node;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.config.models.RenderingConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.graphics.CharacterRenderer;
import pl.shooter.engine.graphics.ProceduralCharacterRenderer;
import pl.shooter.engine.graphics.SpriteCharacterRenderer;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import pl.shooter.engine.world.GameMap;
import pl.shooter.engine.world.JsonMap;
import pl.shooter.engine.world.TiledGameMap;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the game world. 
 * Updated to use new Asset Architecture and EngineConfig.
 */
public class RenderSystem extends GameSystem {
    private final ShapeRenderer shapeRenderer;
    private final SpriteBatch spriteBatch;
    private final OrthographicCamera camera;
    private final Viewport viewport;
    private final AssetService assetService;
    private EngineConfig config;
    private GameplayConfig gameplayConfig;
    private RenderingConfig renderingConfig;
    private final BitmapFont nameFont;

    private GameMap currentMap;
    private OrthogonalTiledMapRenderer tiledMapRenderer;
    private final Vector3 mouseBuffer = new Vector3();

    private FrameBuffer sceneFbo;
    private ShaderProgram lightingShader;
    private LightSystem lightSystem;
    /** Drawn inside the scene buffer, so the lighting pass modulates them. */
    private final List<pl.shooter.engine.graphics.EnvironmentLayer> environmentLayers = new ArrayList<>();
    /** Drawn after the lighting composite — haze must not be darkened by the night ambient. */
    private pl.shooter.engine.graphics.FogOverlay fogOverlay;
    private boolean showDebugPaths = false;
    private boolean showDebugHitboxes = false;
    private boolean showEnemySight = false;

    private TextureRegion[][] cachedTiles;
    private String lastTilesetPath;
    private Animation<TextureRegion> lightningAnimation;

    public RenderSystem(EntityManager entityManager, AssetService assetService, SpriteBatch batch, ShapeRenderer shapeRenderer, RenderingConfig renderingConfig, pl.shooter.engine.events.EventBus eventBus) {
        super(entityManager);
        this.assetService = assetService;
        this.spriteBatch = batch;
        this.shapeRenderer = shapeRenderer;
        this.renderingConfig = renderingConfig;
        this.camera = new OrthographicCamera();
        this.viewport = new FitViewport(renderingConfig.getWidth(), renderingConfig.getHeight(), camera);
        this.nameFont = new BitmapFont();
        this.nameFont.getData().setScale(0.8f);
        eventBus.subscribe(pl.shooter.engine.events.RaycastEvent.class, this::onRaycast);
        eventBus.subscribe(pl.shooter.engine.events.CameraShakeEvent.class, this::onCameraShake);
    }

    public void onCameraShake(pl.shooter.engine.events.CameraShakeEvent event) {
        if (gameplayConfig != null && !gameplayConfig.enableCameraShake) return;

        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class);
        if (!players.isEmpty()) {
            Entity player = players.getFirst();
            CameraShakeComponent shake = entityManager.getComponent(player, CameraShakeComponent.class);
            if (shake == null) {
                shake = new CameraShakeComponent(event.intensity, event.duration);
                entityManager.addComponent(player, shake);
            } else {
                // Stack or refresh shake
                shake.intensity = Math.max(shake.intensity, event.intensity);
                shake.timer = Math.max(shake.timer, event.duration);
                shake.duration = Math.max(shake.duration, event.duration);
            }
        }
    }

    public void init(EngineConfig engineConfig, GameplayConfig gameplayConfig) {
        this.config = engineConfig;
        this.gameplayConfig = gameplayConfig;
        initShaders(engineConfig);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        // Initialize Lightning Animation
        try {
            TextureAtlas atlas = assetService.getAtlas("assets/data/textures/entities/projectiles/lightning/sprites/lightning.atlas");
            if (atlas != null) {
                lightningAnimation = new Animation<>(0.03f, atlas.findRegions("lightning"), Animation.PlayMode.LOOP);
            }
        } catch (Exception e) {
            Gdx.app.error("RenderSystem", "Failed to load lightning atlas: " + e.getMessage());
        }
    }

    private void initShaders(EngineConfig config) {
        String shaderBase = "assets/" + config.paths.shaders + "/";
        String vert = Gdx.files.internal(shaderBase + "lighting.vert").readString();
        String frag = Gdx.files.internal(shaderBase + "lighting.frag").readString();
        this.lightingShader = new ShaderProgram(vert, frag);
        if (!lightingShader.isCompiled()) {
            Gdx.app.error("RenderSystem", "Shader compilation failed: " + lightingShader.getLog());
        }
    }

    public void setMap(GameMap map) {
        this.currentMap = map;
        this.cachedTiles = null;
        if (tiledMapRenderer != null) {
            tiledMapRenderer.dispose();
            tiledMapRenderer = null;
        }
        if (map instanceof TiledGameMap tgm && tgm.getTiledMap() != null) {
            tiledMapRenderer = new OrthogonalTiledMapRenderer(tgm.getTiledMap(), spriteBatch);
        }
    }

    private final List<RaycastEffect> raycastEffects = new ArrayList<>();

    public void onRaycast(pl.shooter.engine.events.RaycastEvent event) {
        raycastEffects.add(new RaycastEffect(event.startX, event.startY, event.endX, event.endY, event.laserColor, event.beamWidth, event.type));
    }

    private void renderRaycasts() {
        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Line);

        for (int i = raycastEffects.size() - 1; i >= 0; i--) {
            RaycastEffect effect = raycastEffects.get(i);
            
            // Render only LASER types here (procedural)
            if (effect.type == pl.shooter.engine.events.RaycastEvent.Type.LASER || !"SPRITE".equalsIgnoreCase(config.rendererMode)) {
                Gdx.gl.glLineWidth(effect.beamWidth);
                shapeRenderer.setColor(Color.valueOf(effect.color));
                shapeRenderer.line(effect.startX, effect.startY, effect.endX, effect.endY);
            }

            effect.timer -= Gdx.graphics.getDeltaTime();
            if (effect.timer <= 0) {
                raycastEffects.remove(i);
            }
        }
        shapeRenderer.end();
        Gdx.gl.glLineWidth(1.0f);
    }

    private void renderRaycastSprites() {
        if (!"SPRITE".equalsIgnoreCase(config.rendererMode)) return;

        spriteBatch.setProjectionMatrix(camera.combined);
        spriteBatch.begin();
        for (RaycastEffect effect : raycastEffects) {
            if (effect.type == pl.shooter.engine.events.RaycastEvent.Type.LIGHTNING && lightningAnimation != null) {
                float dist = Vector2.dst(effect.startX, effect.startY, effect.endX, effect.endY);
                float angle = MathUtils.atan2(effect.endY - effect.startY, effect.endX - effect.startX) * MathUtils.radiansToDegrees;
                
                // Animate based on remaining life
                float stateTime = 0.25f - effect.timer;
                TextureRegion frame = lightningAnimation.getKeyFrame(stateTime);
                
                spriteBatch.setColor(Color.valueOf(effect.color));
                // We draw the lightning sprite stretched from start to end
                // Origin is center-left (0, height/2)
                float beamHeight = effect.beamWidth * 16f; // Scale height by beamWidth
                spriteBatch.draw(frame, 
                    effect.startX, effect.startY - beamHeight/2, 
                    0, beamHeight/2, 
                    dist, beamHeight, 
                    1.0f, 1.0f, 
                    angle);
            }
        }
        spriteBatch.setColor(Color.WHITE);
        spriteBatch.end();
    }

    private static class RaycastEffect {
        float startX, startY, endX, endY;
        String color;
        float beamWidth;
        float timer = 0.25f; // Laser flash duration
        pl.shooter.engine.events.RaycastEvent.Type type;

        RaycastEffect(float sx, float sy, float ex, float ey, String color, float beamWidth, pl.shooter.engine.events.RaycastEvent.Type type) {
            this.startX = sx; this.startY = sy; this.endX = ex; this.endY = ey;
            this.color = color;
            this.beamWidth = beamWidth;
            this.type = type;
        }
    }

    /**
     * Attaches the light system driving the final lighting pass. Passing {@code null} (or never
     * calling this) renders the scene without any lighting modulation.
     *
     * <p>The render system takes over the lifecycle of the light system it was given — it drives
     * its {@code update}/{@code resize} and disposes it in {@link #dispose()}.
     */
    public void setLightSystem(LightSystem lightSystem) { this.lightSystem = lightSystem; }

    /**
     * Registers an environmental layer (precipitation, later animated backgrounds) to be drawn
     * inside the scene buffer.
     *
     * <p>Unlike the light system, layers are **not** owned here — whoever created one keeps its
     * lifecycle, because a layer's simulation lives in an engine-registered system that already gets
     * {@code resize} and {@code dispose} calls.
     */
    public void addEnvironmentLayer(pl.shooter.engine.graphics.EnvironmentLayer layer) {
        if (layer != null) environmentLayers.add(layer);
    }

    /** Sets the haze drawn after the lighting composite. Not owned here — see above. */
    public void setFogOverlay(pl.shooter.engine.graphics.FogOverlay fogOverlay) {
        this.fogOverlay = fogOverlay;
    }
    public void setShowDebugPaths(boolean show) { this.showDebugPaths = show; }
    public void setShowDebugHitboxes(boolean show) { this.showDebugHitboxes = show; }
    public void setShowEnemySight(boolean show) { 
        this.showEnemySight = show; 
        pl.shooter.engine.logging.EngineLoggers.RENDER.debug("RenderSystem: showEnemySight set to {}", show);
    }

    @Override
    public void update(float deltaTime) {
        updateCamera(deltaTime);
        viewport.apply();

        List<Entity> texturedEntities = entityManager.getEntitiesWithComponents(TransformComponent.class, TextureComponent.class);
        List<Entity> animatedEntities = entityManager.getEntitiesWithComponents(TransformComponent.class, AnimationComponent.class);
        List<Entity> primitiveEntities = entityManager.getEntitiesWithComponents(TransformComponent.class, ObjectRendererComponent.class);
        List<Entity> hybridEntities = entityManager.getEntitiesWithComponents(TransformComponent.class, RendererComponent.class);
        List<Entity> healthEntities = entityManager.getEntitiesWithComponents(HealthComponent.class, TransformComponent.class);
        List<Entity> namedEntities = entityManager.getEntitiesWithComponents(TransformComponent.class, NameComponent.class);

        if (sceneFbo != null) {
            sceneFbo.begin();
            ScreenUtils.clear(0.05f, 0.05f, 0.05f, 1);
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

            if (tiledMapRenderer != null) {
                tiledMapRenderer.setView(camera);
                tiledMapRenderer.render();
            } else if (currentMap instanceof JsonMap jm && jm.getTilesetPath() != null) {
                spriteBatch.setProjectionMatrix(camera.combined);
                spriteBatch.begin();
                spriteBatch.setColor(Color.WHITE);
                renderJsonMap(jm);
                spriteBatch.end();
            } else {
                shapeRenderer.setProjectionMatrix(camera.combined);
                shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
                if (currentMap != null) renderMapLegacy(currentMap);
                shapeRenderer.end();
            }

            shapeRenderer.setProjectionMatrix(camera.combined);
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            renderDecals(entityManager.getEntitiesWithComponents(DecalComponent.class, TransformComponent.class));
            shapeRenderer.end();

            shapeRenderer.setProjectionMatrix(camera.combined);
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            renderPrimitiveEntities(primitiveEntities);
            renderHybridEntities(hybridEntities, null, shapeRenderer);
            if (gameplayConfig != null && gameplayConfig.showHealthBars) {
                renderHealthBars(healthEntities);
            }
            shapeRenderer.end();

            renderRaycasts();

            spriteBatch.setProjectionMatrix(camera.combined);
            spriteBatch.begin();
            renderTexturedEntities(texturedEntities);
            renderAnimatedEntities(animatedEntities);
            renderHybridEntities(hybridEntities, spriteBatch, null);
            renderDamageNumbers(entityManager.getEntitiesWithComponents(TextComponent.class, TransformComponent.class), deltaTime);
            if (gameplayConfig != null && gameplayConfig.showUnitNames) {
                renderUnitNames(namedEntities);
            }
            spriteBatch.end();

            renderRaycastSprites();
            renderEnvironmentLayers();

            sceneFbo.end();
        }

        if (lightSystem != null) {
            lightSystem.setProjectionMatrix(camera.combined);
            lightSystem.update(deltaTime);
        }

        renderFinalPass();
        
        // Final debug overlay - outside FBO and lighting
        if (showDebugPaths || showDebugHitboxes || showEnemySight) {
            renderDebugInfo();
        }
    }

    private void renderHybridEntities(List<Entity> entities, SpriteBatch batch, ShapeRenderer shapes) {
        for (Entity entity : entities) {
            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
            RendererComponent rc = entityManager.getComponent(entity, RendererComponent.class);
            AnimationComponent anim = entityManager.getComponent(entity, AnimationComponent.class);

            if (rc != null && rc.renderer != null) {
                // Apply blend mode
                if (rc.blendMode == RendererComponent.BlendMode.ADDITIVE) {
                    if (batch != null) batch.setBlendFunction(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE);
                    if (shapes != null) Gdx.gl.glBlendFunc(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE);
                }

                // If rendering with ShapeRenderer (procedural pass)
                if (shapes != null && rc.renderer instanceof ProceduralCharacterRenderer) {
                    rc.renderer.render(batch, shapes, t.x, t.y, t.rotation, anim, getEntityTint(entity));
                }
                // If rendering with SpriteBatch (sprite pass)
                else if (batch != null && rc.renderer instanceof SpriteCharacterRenderer) {
                    rc.renderer.render(batch, shapes, t.x, t.y, t.rotation, anim, getEntityTint(entity));
                }

                // Restore normal blend mode if it was changed
                if (rc.blendMode == RendererComponent.BlendMode.ADDITIVE) {
                    if (batch != null) batch.setBlendFunction(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA);
                    if (shapes != null) Gdx.gl.glBlendFunc(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA);
                }
            }
        }
    }

    private void renderJsonMap(JsonMap map) {
        int[][] data = map.getTileData();
        if (data == null) return;
        int ts = map.getTileSize();
        int ds = map.getDisplaySize();
        
        Texture tileset = assetService.getTexture(map.getTilesetPath());
        if (tileset == null) return;

        if (cachedTiles == null || !map.getTilesetPath().equals(lastTilesetPath)) {
            cachedTiles = TextureRegion.split(tileset, ts, ts);
            lastTilesetPath = map.getTilesetPath();
        }

        float startX = camera.position.x - viewport.getWorldWidth() / 2 - ds;
        float startY = camera.position.y - viewport.getWorldHeight() / 2 - ds;
        float endX = camera.position.x + viewport.getWorldWidth() / 2 + ds;
        float endY = camera.position.y + viewport.getWorldHeight() / 2 + ds;
        int startGridX = Math.max(0, (int) (startX / ds));
        int startGridY = Math.max(0, (int) (startY / ds));
        int endGridX = Math.min(data[0].length, (int) (endX / ds) + 1);
        int endGridY = Math.min(data.length, (int) (endY / ds) + 1);

        int colsInTileset = tileset.getWidth() / ts;
        for (int y = startGridY; y < endGridY; y++) {
            for (int x = startGridX; x < endGridX; x++) {
                int tileId = data[y][x];
                int row = tileId / colsInTileset;
                int col = tileId % colsInTileset;
                if (row >= 0 && row < cachedTiles.length && col >= 0 && col < cachedTiles[0].length) {
                    spriteBatch.draw(cachedTiles[row][col], x * ds, y * ds, ds, ds);
                }
            }
        }
    }

    private void renderMapLegacy(GameMap map) {
        float ts = 32f;
        float startX = camera.position.x - viewport.getWorldWidth() / 2 - ts;
        float startY = camera.position.y - viewport.getWorldHeight() / 2 - ts;
        float endX = camera.position.x + viewport.getWorldWidth() / 2 + ts;
        float endY = camera.position.y + viewport.getWorldHeight() / 2 + ts;
        for (float x = startX; x < endX; x += ts) {
            for (float y = startY; y < endY; y += ts) {
                float wx = (float)Math.floor(x / ts) * ts;
                float wy = (float)Math.floor(y / ts) * ts;
                float speed = map.getSpeedMultiplier(wx + ts/2, wy + ts/2);
                if (!map.isWalkable(wx + ts/2, wy + ts/2)) shapeRenderer.setColor(0.3f, 0.3f, 0.3f, 1);
                else if (speed < 0.4f) shapeRenderer.setColor(0.1f, 0.2f, 0.4f, 1);
                else shapeRenderer.setColor(0.15f, 0.15f, 0.15f, 1);
                shapeRenderer.rect(wx, wy, ts, ts);
            }
        }
    }

    private void renderDecals(List<Entity> decalEntities) {
        for (Entity entity : decalEntities) {
            DecalComponent d = entityManager.getComponent(entity, DecalComponent.class);
            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
            
            float alpha = 1.0f - (d.timer / d.duration);
            shapeRenderer.setColor(d.color.r, d.color.g, d.color.b, d.color.a * alpha);
            shapeRenderer.circle(t.x, t.y, d.size);
        }
    }

    private void renderPrimitiveEntities(List<Entity> entities) {
        for (Entity entity : entities) {
            if (entityManager.hasComponent(entity, TextureComponent.class) || 
                entityManager.hasComponent(entity, AnimationComponent.class) ||
                entityManager.hasComponent(entity, RendererComponent.class)) {
                
                continue;
            }
            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
            ObjectRendererComponent r = entityManager.getComponent(entity, ObjectRendererComponent.class);
            
            HealthComponent h = entityManager.getComponent(entity, HealthComponent.class);
            float alpha = 1.0f;
            if (h != null && h.isDead) {
                // Determine duration based on blood presence
                float duration = h.hasBlood ? h.bloodDecalDuration : h.corpseDuration;
                alpha = Math.max(0, 1.0f - (h.deathTimer / duration));
            }
            
            shapeRenderer.setColor(r.color.r, r.color.g, r.color.b, r.color.a * alpha);
            if (r.isCircle) shapeRenderer.circle(t.x, t.y, r.radius);
            else shapeRenderer.rect(t.x - r.radius, t.y - r.radius, r.radius * 2, r.radius * 2);
        }
    }

    private void renderTexturedEntities(List<Entity> entities) {
        for (Entity entity : entities) {
            if (entityManager.hasComponent(entity, AnimationComponent.class) ||
                entityManager.hasComponent(entity, RendererComponent.class)) continue;
            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
            TextureComponent tex = entityManager.getComponent(entity, TextureComponent.class);
            Texture texture = assetService.getTexture(tex.assetPath);
            if (texture == null) {
                assetService.loadTexture(tex.assetPath);
                texture = assetService.getTexture(tex.assetPath);
            }
            if (texture != null) {
                TextureRegion region = new TextureRegion(texture);
                spriteBatch.setColor(getEntityTint(entity));
                spriteBatch.draw(region, 
                    t.x - tex.width / 2, t.y - tex.height / 2, 
                    tex.width / 2, tex.height / 2, 
                    tex.width, tex.height, 
                    1, 1, t.rotation - 90);
            }
        }
    }

    private void renderAnimatedEntities(List<Entity> entities) {
        for (Entity entity : entities) {
            if (entityManager.hasComponent(entity, RendererComponent.class)) continue;
            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
            AnimationComponent anim = entityManager.getComponent(entity, AnimationComponent.class);
            TextureRegion frame = anim.getCurrentKeyFrame();
            if (frame != null) {
                spriteBatch.setColor(getEntityTint(entity));
                spriteBatch.draw(frame, t.x - anim.width / 2, t.y - anim.height / 2, anim.width / 2, anim.height / 2, anim.width, anim.height, 1, 1, t.rotation - 90);
            }
        }
    }

    private void renderUnitNames(List<Entity> entities) {
        float baseHeight = 1080f;
        float fontScale = (renderingConfig.getHeight() / baseHeight) * 1.5f;
        nameFont.getData().setScale(fontScale);
        
        GlyphLayout layout = new GlyphLayout();

        for (Entity entity : entities) {
            HealthComponent h = entityManager.getComponent(entity, HealthComponent.class);
            if (h != null && h.isDead) continue;
            
            boolean isPlayer = entityManager.hasComponent(entity, PlayerComponent.class);
            boolean isProjectile = entityManager.hasComponent(entity, ProjectileComponent.class);
            
            if (isPlayer && !gameplayConfig.showPlayerName) continue;
            if (isProjectile && !gameplayConfig.showProjectileNames) continue;
            if (!isPlayer && !isProjectile && !gameplayConfig.showUnitNames) continue;

            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
            NameComponent n = entityManager.getComponent(entity, NameComponent.class);
            if (n == null) continue;
            
            layout.setText(nameFont, n.name);
            
            float offset = 40f * (renderingConfig.getHeight() / baseHeight);
            nameFont.setColor(1, 1, 1, 0.9f);
            nameFont.draw(spriteBatch, layout, t.x - layout.width / 2, t.y + offset);
        }
    }

    private Color getEntityTint(Entity entity) {
        HealthComponent h = entityManager.getComponent(entity, HealthComponent.class);
        float alpha = 1.0f;
        boolean isFlashing = false;

        if (h != null) {
            if (h.isDead) {
                float duration = h.corpseDuration;
                alpha = Math.max(0, 1.0f - (h.deathTimer / duration));
            } else if (h.hitFlashTimer > 0 && (gameplayConfig == null || gameplayConfig.enableHitFlash)) {
                isFlashing = true;
            }
        }

        if (isFlashing) return new Color(2f, 2f, 2f, 1f); // Overbright white

        ObjectRendererComponent r = entityManager.getComponent(entity, ObjectRendererComponent.class);
        if (r != null) return new Color(r.color.r, r.color.g, r.color.b, r.color.a * alpha);

        RendererComponent rc = entityManager.getComponent(entity, RendererComponent.class);
        if (rc != null && rc.properties != null && rc.properties.has("primaryColor")) {
            try {
                Color color = Color.valueOf(rc.properties.get("primaryColor").asText());
                return new Color(color.r, color.g, color.b, color.a * alpha);
            } catch (Exception e) {
                // Silently fallback if color format is invalid
            }
        }
        return new Color(1, 1, 1, alpha);
    }

    private void renderHealthBars(List<Entity> healthEntities) {
        for (Entity entity : healthEntities) {
            HealthComponent h = entityManager.getComponent(entity, HealthComponent.class);
            if (h.isDead) continue;
            
            boolean isPlayer = entityManager.hasComponent(entity, PlayerComponent.class);
            boolean isProjectile = entityManager.hasComponent(entity, ProjectileComponent.class);

            if (isProjectile && !gameplayConfig.showProjectileHealthBars) continue;
            if (!isPlayer && !isProjectile && !gameplayConfig.showHealthBars) continue;
            
            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
            
            // Adjust height based on entity size
            float offset = 40f;
            ColliderComponent c = entityManager.getComponent(entity, ColliderComponent.class);
            if (c != null) {
                offset = c.radius + 15f;
            }
            
            drawHealthBar(t.x, t.y + offset, h);
        }
    }

    private void drawHealthBar(float x, float y, HealthComponent health) {
        float width = 80f;
        float barHeight = 8f;
        shapeRenderer.setColor(Color.RED);
        shapeRenderer.rect(x - width/2, y, width, barHeight);
        shapeRenderer.setColor(Color.GREEN);
        shapeRenderer.rect(x - width/2, y, width * (health.hp / health.maxHp), barHeight);
    }

    private void renderDamageNumbers(List<Entity> entities, float deltaTime) {
        for (Entity entity : entities) {
            TextComponent tc = entityManager.getComponent(entity, TextComponent.class);
            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
            VelocityComponent v = entityManager.getComponent(entity, VelocityComponent.class);

            tc.lifetime -= deltaTime;
            if (tc.lifetime <= 0) {
                entityManager.removeEntity(entity);
                continue;
            }

            if (v != null) {
                t.x += v.vx * deltaTime;
                t.y += v.vy * deltaTime;
            }

            nameFont.getData().setScale(tc.size);

            // Dark outline so the number stays readable on any background and in any colour.
            // Non-lethal hits are white / yellow and were washing out against bright maps and
            // the (light) boss sprite, so only the red lethal number was clearly visible.
            nameFont.setColor(0f, 0f, 0f, tc.color.a);
            float outline = 1.5f;
            nameFont.draw(spriteBatch, tc.text, t.x - outline, t.y);
            nameFont.draw(spriteBatch, tc.text, t.x + outline, t.y);
            nameFont.draw(spriteBatch, tc.text, t.x, t.y - outline);
            nameFont.draw(spriteBatch, tc.text, t.x, t.y + outline);

            nameFont.setColor(tc.color);
            nameFont.draw(spriteBatch, tc.text, t.x, t.y);

            nameFont.getData().setScale(0.8f);
            nameFont.setColor(Color.WHITE);
        }
    }

    private void updateCamera(float deltaTime) {
        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class);
        if (!players.isEmpty()) {
            Entity player = players.getFirst();
            TransformComponent tc = entityManager.getComponent(player, TransformComponent.class);
            camera.position.lerp(new Vector3(tc.x, tc.y, 0), 0.1f);

            // Apply screenshake
            CameraShakeComponent shake = entityManager.getComponent(player, CameraShakeComponent.class);
            if (shake != null && shake.timer > 0) {
                float currentIntensity = shake.intensity * (shake.timer / shake.duration);
                camera.position.add(
                    com.badlogic.gdx.math.MathUtils.random(-1f, 1f) * currentIntensity,
                    com.badlogic.gdx.math.MathUtils.random(-1f, 1f) * currentIntensity,
                    0
                );
                shake.timer -= deltaTime;
                if (shake.timer <= 0) {
                    entityManager.removeComponent(player, CameraShakeComponent.class);
                }
            }
            
            camera.update();
        }
    }

    /**
     * Draws the environmental layers (precipitation today, animated backgrounds later) into the
     * scene frame buffer, in screen space.
     *
     * <p>Inside the buffer on purpose: the lighting composite then modulates them, so rain goes dark
     * at night together with the rest of the scene. The projection is switched to 1:1 for them and
     * left that way — every pass of the next frame sets its own projection anyway.
     */
    private void renderEnvironmentLayers() {
        if (environmentLayers.isEmpty()) return;

        spriteBatch.getProjectionMatrix().setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        spriteBatch.begin();
        for (int i = 0; i < environmentLayers.size(); i++) {
            environmentLayers.get(i).render(spriteBatch);
        }
        spriteBatch.end();
    }

    private void renderFinalPass() {
        // Without a light system (map with "lightingEnabled": false) the scene goes to the screen
        // unmodulated — the lighting shader would sample an unbound lightmap and darken everything.
        boolean lit = lightSystem != null;

        // Use a 1:1 projection for drawing the FBO texture to the screen
        spriteBatch.getProjectionMatrix().setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        if (lit) spriteBatch.setShader(lightingShader);
        spriteBatch.begin();
        spriteBatch.setColor(Color.WHITE);
        if (lit) {
            lightSystem.getLightMapTexture().bind(1);
            lightingShader.setUniformi("u_lightmap", 1);
            Color amb = lightSystem.getAmbientColor();
            lightingShader.setUniformf("u_ambientColor", amb.r, amb.g, amb.b, amb.a);
            Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
        }
        if (sceneFbo != null) {
            Texture fboTexture = sceneFbo.getColorBufferTexture();
            // Draw full screen
            spriteBatch.draw(fboTexture, 0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), 0, 0, fboTexture.getWidth(), fboTexture.getHeight(), false, true);
        }
        spriteBatch.end();
        spriteBatch.setShader(null);

        // Fog goes on top of the lit scene: inside the buffer the night ambient would darken it,
        // while haze keeps glowing in the dark.
        if (fogOverlay != null && fogOverlay.isVisible()) {
            spriteBatch.begin();
            fogOverlay.render(spriteBatch, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            spriteBatch.end();
        }
    }

    private void renderDebugInfo() {
        pl.shooter.engine.logging.EngineLoggers.RENDER.trace("Executing renderDebugInfo: Paths={}, Hitboxes={}, Sight={}", showDebugPaths, showDebugHitboxes, showEnemySight);
        Gdx.gl.glLineWidth(3.0f);
        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        if (showDebugHitboxes) {
            shapeRenderer.setColor(Color.RED);
            List<Entity> colliders = entityManager.getEntitiesWithComponents(TransformComponent.class, ColliderComponent.class);
            for (Entity entity : colliders) {
                TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
                ColliderComponent c = entityManager.getComponent(entity, ColliderComponent.class);
                shapeRenderer.circle(t.x, t.y, c.radius);
                
                // Draw logical "forward" indicator (0 degrees relative to t.rotation)
                shapeRenderer.setColor(Color.GREEN);
                float lineLen = c.radius + 10f;
                float fx = t.x + (float)Math.cos(Math.toRadians(t.rotation)) * lineLen;
                float fy = t.y + (float)Math.sin(Math.toRadians(t.rotation)) * lineLen;
                shapeRenderer.line(t.x, t.y, fx, fy);
                shapeRenderer.setColor(Color.RED);
            }
        }
        if (showDebugPaths) {
            shapeRenderer.setColor(Color.CYAN);
            int ts = 32;
            if (currentMap instanceof JsonMap jm) ts = jm.getDisplaySize();
            float offset = ts / 2f;

            List<Entity> aiEntities = entityManager.getEntitiesWithComponents(AIComponent.class);
            for (Entity entity : aiEntities) {
                AIComponent ai = entityManager.getComponent(entity, AIComponent.class);
                if (ai.currentPath != null && ai.currentPath.getCount() > 0) {
                    for (int i = 0; i < ai.currentPath.getCount() - 1; i++) {
                        Node n1 = ai.currentPath.get(i);
                        Node n2 = ai.currentPath.get(i + 1);
                        shapeRenderer.line(n1.x * ts + offset, n1.y * ts + offset, n2.x * ts + offset, n2.y * ts + offset);
                    }
                }
            }
        }
        if (showEnemySight) {
            List<Entity> enemies = entityManager.getEntitiesWithComponents(AIComponent.class, TransformComponent.class);
            List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class);
            
            if (!players.isEmpty()) {
                Entity player = players.get(0);
                TransformComponent pt = entityManager.getComponent(player, TransformComponent.class);
                
                for (Entity enemy : enemies) {
                    TransformComponent et = entityManager.getComponent(enemy, TransformComponent.class);
                    AIComponent ai = entityManager.getComponent(enemy, AIComponent.class);
                    
                    float dist = com.badlogic.gdx.math.Vector2.dst(et.x, et.y, pt.x, pt.y);
                    if (dist <= ai.detectRange) {
                        shapeRenderer.setColor(Color.YELLOW);
                        shapeRenderer.line(et.x, et.y, pt.x, pt.y);
                    }
                }
            }
        }
        shapeRenderer.end();
        Gdx.gl.glLineWidth(1.0f);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height);
        if (sceneFbo != null) sceneFbo.dispose();
        sceneFbo = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
        if (lightSystem != null) lightSystem.resize(width, height);
    }

    public OrthographicCamera getCamera() { return camera; }

    public EntityManager getEntityManager() {
        return entityManager;
    }

    @Override
    public void dispose() {
        if (lightingShader != null) lightingShader.dispose();
        if (sceneFbo != null) sceneFbo.dispose();
        if (nameFont != null) nameFont.dispose();
        // The light system is not registered with the engine, so nothing else would free its
        // frame buffer and gradient texture — they leaked on every map change.
        if (lightSystem != null) {
            lightSystem.dispose();
            lightSystem = null;
        }
    }
}
