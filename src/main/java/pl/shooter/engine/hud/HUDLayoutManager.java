package pl.shooter.engine.hud;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.fasterxml.jackson.databind.ObjectMapper;

import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.config.models.hud.BarElementConfig;
import pl.shooter.engine.config.models.hud.HUDElementConfig;
import pl.shooter.engine.config.models.hud.HUDLayoutConfig;
import pl.shooter.engine.config.models.hud.IconElementConfig;
import pl.shooter.engine.config.models.hud.PanelElementConfig;
import pl.shooter.engine.config.models.hud.TextElementConfig;
import pl.shooter.engine.config.models.hud.SlotListElementConfig;
import pl.shooter.engine.config.models.hud.TextGroupElementConfig;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.hud.element.BarElement;
import pl.shooter.engine.hud.element.HUDElement;
import pl.shooter.engine.hud.element.IconElement;
import pl.shooter.engine.hud.element.PanelElement;
import pl.shooter.engine.hud.element.TextElement;
import pl.shooter.engine.hud.element.SlotListElement;
import pl.shooter.engine.hud.element.TextGroupElement;

/**
 * Manages HUD layout configuration and rendering.
 * Loads configuration from hud-layout.json files and coordinates element rendering.
 */
public class HUDLayoutManager {
    private final EntityManager entityManager;
    private final AssetService assetService;
    private final HUDTemplateEngine templateEngine;
    private final ObjectMapper objectMapper;
    
    private List<HUDElement> elements;
    private HUDLayoutConfig config;
    private boolean initialized = false;
    private boolean useFallback = false;
    
    public HUDLayoutManager(EntityManager entityManager, AssetService assetService) {
        this.entityManager = entityManager;
        this.assetService = assetService;
        this.templateEngine = new HUDTemplateEngine(entityManager);
        this.objectMapper = new ObjectMapper();
        this.elements = new ArrayList<>();
    }
    
    /**
     * Load HUD layout configuration.
     * Tries map-specific config first, then global config, then falls back to hardcoded layout.
     */
    public void loadLayout(String mapPath) {
        elements.clear();
        initialized = false;
        useFallback = false;
        
        // Try map-specific config
        if (mapPath != null && !mapPath.isEmpty()) {
            String mapConfigPath = "assets/world/maps/" + mapPath + "/data/hud-layout.json";
            if (tryLoadConfig(mapConfigPath)) {
                initialized = true;
                return;
            }
        }
        
        // Try global config
        String globalConfigPath = "assets/data/configs/hud-layout.json";
        if (tryLoadConfig(globalConfigPath)) {
            initialized = true;
            return;
        }
        
        // Fall back to hardcoded layout
        useFallback = true;
        createFallbackLayout();
        initialized = true;
    }
    
    private boolean tryLoadConfig(String path) {
        try {
            FileHandle file = Gdx.files.internal(path);
            if (!file.exists()) {
                return false;
            }
            
            String json = file.readString();
            config = objectMapper.readValue(json, HUDLayoutConfig.class);
            
            if (config != null && config.layout != null && config.layout.elements != null) {
                buildElementsFromConfig(config.layout.elements);
                return true;
            }
            
            return false;
        } catch (Exception e) {
            System.err.println("Failed to load HUD layout from " + path + ": " + e.getMessage());
            return false;
        }
    }
    
    private void buildElementsFromConfig(List<HUDElementConfig> configs) {
        for (HUDElementConfig elementConfig : configs) {
            HUDElement element = createElementFromConfig(elementConfig);
            if (element != null) {
                elements.add(element);
            }
        }
    }
    
    private HUDElement createElementFromConfig(HUDElementConfig config) {
        HUDPosition position = new HUDPosition(
            config.position.x,
            config.position.y,
            config.position.anchor,
            config.position.offsetX,
            config.position.offsetY
        );
        
        HUDElement element = null;
        if (config instanceof TextElementConfig) {
            element = createTextElement((TextElementConfig) config, position);
        } else if (config instanceof TextGroupElementConfig) {
            element = createTextGroupElement((TextGroupElementConfig) config, position);
        } else if (config instanceof BarElementConfig) {
            element = createBarElement((BarElementConfig) config, position);
        } else if (config instanceof PanelElementConfig) {
            element = createPanelElement((PanelElementConfig) config, position);
        } else if (config instanceof IconElementConfig) {
            element = createIconElement((IconElementConfig) config, position);
        } else if (config instanceof SlotListElementConfig) {
            element = createSlotListElement((SlotListElementConfig) config, position);
        }

        // Honor the config `visible` flag (applies to top-level elements and panel children).
        if (element != null) {
            element.setVisible(config.visible);
        }
        return element;
    }
    
    private TextElement createTextElement(TextElementConfig config, HUDPosition position) {
        return new TextElement(
            config.id,
            config.dataSource,
            position,
            config.text,
            config.fontSize,
            config.color,
            config.shadow,
            config.shadowColor,
            config.shadowOffsetX,
            config.shadowOffsetY
        );
    }
    
    private TextGroupElement createTextGroupElement(TextGroupElementConfig config, HUDPosition position) {
        TextGroupElement element = new TextGroupElement(config.id, config.dataSource, position);
        
        if (config.elements != null) {
            for (TextGroupElementConfig.TextSubElementConfig subConfig : config.elements) {
                element.addSubElement(
                    subConfig.text,
                    subConfig.fontSize,
                    subConfig.color,
                    subConfig.shadow,
                    subConfig.shadowColor,
                    subConfig.shadowOffsetX,
                    subConfig.shadowOffsetY,
                    subConfig.offsetX,
                    subConfig.offsetY
                );
            }
        }
        
        return element;
    }
    
    private BarElement createBarElement(BarElementConfig config, HUDPosition position) {
        return new BarElement(
            config.id,
            config.dataSource,
            position,
            config.size.width,
            config.size.height,
            config.colors.background,
            config.colors.fill,
            config.colors.warning,
            config.colors.critical,
            config.direction
        );
    }
    
    private PanelElement createPanelElement(PanelElementConfig config, HUDPosition position) {
        PanelElement panel = new PanelElement(
            config.id,
            config.dataSource,
            position,
            config.size.width,
            config.size.height,
            config.backgroundColor
        );
        
        if (config.elements != null) {
            for (HUDElementConfig childConfig : config.elements) {
                HUDElement child = createElementFromConfig(childConfig);
                if (child != null) {
                    panel.addChild(child);
                }
            }
        }
        
        return panel;
    }
    
    private IconElement createIconElement(IconElementConfig config, HUDPosition position) {
        return new IconElement(
            config.id,
            config.dataSource,
            position,
            config.size,
            config.defaultIcon,
            config.tint,
            config.preserveAspectRatio,
            assetService
        );
    }

    private SlotListElement createSlotListElement(SlotListElementConfig config, HUDPosition position) {
        return new SlotListElement(
            config.id, config.dataSource, position,
            config.direction, config.slotSize, config.spacing, config.maxSlots,
            config.activeHighlightColor, config.backgroundColor,
            config.showCount, config.showIndex, config.defaultIcon, config.iconTint,
            entityManager, assetService);
    }
    
    private void createFallbackLayout() {
        // Create a simple fallback layout matching the original UISystem
        // This ensures backwards compatibility
        
        // Health bar
        HUDPosition healthBarPos = new HUDPosition(20, "top", "top-left", 0, -30);
        BarElement healthBar = new BarElement(
            "health_bar",
            "player.health",
            healthBarPos,
            150, 15,
            "#333333", "#00FF00", "#FFFF00", "#FF0000",
            "horizontal"
        );
        elements.add(healthBar);
        
        // Health text
        HUDPosition healthTextPos = new HUDPosition(25, "top", "top-left", 0, -23);
        TextElement healthText = new TextElement(
            "health_text",
            "player.health",
            healthTextPos,
            "HP: {health.hp}",
            18, "#FFFFFF", false, "#000000", 1, 1
        );
        elements.add(healthText);
        
        // More fallback elements can be added as needed
    }
    
    /**
     * Set a global context value (e.g., system messages).
     */
    public void setGlobalValue(String key, Object value) {
        templateEngine.setGlobalValue(key, value);
    }

    /** Configured dim drawn behind persistent center messages; returns defaults when unset. */
    public HUDLayoutConfig.MessageBackdropConfig getMessageBackdrop() {
        return (config != null && config.messageBackdrop != null)
                ? config.messageBackdrop : new HUDLayoutConfig.MessageBackdropConfig();
    }
    
    /**
     * Render all HUD elements.
     */
    public void render(com.badlogic.gdx.graphics.g2d.SpriteBatch batch,
                      com.badlogic.gdx.graphics.g2d.BitmapFont font,
                      com.badlogic.gdx.graphics.glutils.ShapeRenderer shapeRenderer,
                      float viewportWidth, float viewportHeight) {
        if (!initialized) return;
        
        float scale = viewportHeight / 600f;
        
        // Get player entity
        var players = entityManager.getEntitiesWithComponents(pl.shooter.engine.ecs.components.PlayerComponent.class);
        if (players.isEmpty()) return;
        
        pl.shooter.engine.ecs.Entity player = players.getFirst();
        
        // Update icon textures for weapon changes
        pl.shooter.engine.ecs.components.InventoryComponent inv = entityManager.getComponent(
            player, pl.shooter.engine.ecs.components.InventoryComponent.class);
        pl.shooter.engine.ecs.components.WeaponComponent weapon = null;
        if (inv != null) {
            weapon = inv.getActiveWeapon();
        }
        
        for (HUDElement element : elements) {
            if (element instanceof IconElement && "player.weapon".equals(element.getDataSource())) {
                ((IconElement) element).updateTexture(weapon);
            } else if (element instanceof PanelElement) {
                ((PanelElement) element).updateChildWeaponTextures(weapon);
            }
        }
        
        // Render bar elements first (backgrounds)
        shapeRenderer.setProjectionMatrix(batch.getProjectionMatrix());
        shapeRenderer.begin(com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Filled);
        
        for (HUDElement element : elements) {
            if (element instanceof BarElement) {
                ((BarElement) element).render(player, templateEngine, scale, shapeRenderer, viewportWidth, viewportHeight);
            }
        }
        
        shapeRenderer.end();
        
        // Render other elements
        batch.setProjectionMatrix(batch.getProjectionMatrix());
        batch.begin();
        
        for (HUDElement element : elements) {
            if (element instanceof TextElement) {
                ((TextElement) element).render(player, templateEngine, scale, batch, font, viewportWidth, viewportHeight);
            } else if (element instanceof TextGroupElement) {
                ((TextGroupElement) element).render(player, templateEngine, scale, batch, font, viewportWidth, viewportHeight);
            } else if (element instanceof PanelElement) {
                ((PanelElement) element).render(player, templateEngine, scale, batch, font, shapeRenderer, viewportWidth, viewportHeight);
            } else if (element instanceof IconElement) {
                ((IconElement) element).render(player, templateEngine, scale, batch, viewportWidth, viewportHeight);
            } else if (element instanceof SlotListElement) {
                ((SlotListElement) element).render(player, templateEngine, scale, batch, font, shapeRenderer, viewportWidth, viewportHeight);
            }
        }

        batch.end();
    }
    
    /**
     * Check if the manager is using fallback layout.
     */
    public boolean isUsingFallback() {
        return useFallback;
    }
    
    /**
     * Check if the manager is initialized.
     */
    public boolean isInitialized() {
        return initialized;
    }
    
    /**
     * Clear all cached data (e.g., when changing maps).
     */
    public void clearCache() {
        for (HUDElement element : elements) {
            if (element instanceof IconElement) {
                ((IconElement) element).clearCache();
            }
        }
    }
}
