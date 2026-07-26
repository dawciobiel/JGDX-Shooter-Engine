package pl.shooter.engine.hud.element;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.InventoryComponent;
import pl.shooter.engine.ecs.components.UsableItemComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.hud.HUDPosition;
import pl.shooter.engine.hud.HUDTemplateEngine;

/**
 * Renders a row/column of inventory slots bound to a collection data source
 * ({@code player.weapons}, {@code player.items}, {@code player.ammo}). Fully driven by
 * {@link pl.shooter.engine.config.models.hud.SlotListElementConfig}; no layout is
 * hard-coded here beyond the slot geometry.
 */
public class SlotListElement extends HUDElement {
    private final String direction;
    private final float slotSize;
    private final float spacing;
    private final int maxSlots;
    private final Color activeHighlightColor;
    private final Color backgroundColor;
    private final boolean showCount;
    private final boolean showIndex;
    private final String defaultIcon;
    private final Color iconTint;

    private final EntityManager entityManager;
    private final AssetService assetService;

    private final GlyphLayout glyph = new GlyphLayout();
    private final Map<String, Texture> textureCache = new HashMap<>();

    public SlotListElement(String id, String dataSource, HUDPosition position,
                           String direction, float slotSize, float spacing, int maxSlots,
                           String activeHighlightColor, String backgroundColor,
                           boolean showCount, boolean showIndex, String defaultIcon, String iconTint,
                           EntityManager entityManager, AssetService assetService) {
        super(id, dataSource, position);
        this.direction = direction;
        this.slotSize = slotSize;
        this.spacing = spacing;
        this.maxSlots = maxSlots;
        this.activeHighlightColor = Color.valueOf(activeHighlightColor);
        this.backgroundColor = Color.valueOf(backgroundColor);
        this.showCount = showCount;
        this.showIndex = showIndex;
        this.defaultIcon = defaultIcon;
        this.iconTint = Color.valueOf(iconTint);
        this.entityManager = entityManager;
        this.assetService = assetService;
    }

    @Override
    public void render(Entity player, HUDTemplateEngine templateEngine, float scale) {
        // Slots need both ShapeRenderer and SpriteBatch; use the full overload below.
    }

    public void render(Entity player, HUDTemplateEngine templateEngine, float scale,
                       SpriteBatch batch, BitmapFont font, ShapeRenderer shapeRenderer,
                       float viewportWidth, float viewportHeight) {
        if (!visible) return;

        List<HUDSlot> slots = buildSlots(player);
        if (slots.isEmpty()) return;

        boolean horizontal = !"vertical".equalsIgnoreCase(direction);
        float s = slotSize * scale;
        float gap = spacing * scale;
        int n = slots.size();

        float totalW = horizontal ? n * s + (n - 1) * gap : s;
        float totalH = horizontal ? s : n * s + (n - 1) * gap;

        var base = position.calculatePosition(viewportWidth, viewportHeight, scale);
        float startX = base.x;
        float startY = base.y;
        switch (position.getAnchor()) {
            case TOP_CENTER: case CENTER: case BOTTOM_CENTER: startX -= totalW / 2f; break;
            case TOP_RIGHT: case CENTER_RIGHT: case BOTTOM_RIGHT: startX -= totalW; break;
            default: break;
        }
        switch (position.getAnchor()) {
            case CENTER_LEFT: case CENTER: case CENTER_RIGHT: startY -= totalH / 2f; break;
            default: break;
        }

        float pad = Math.max(2f, s * 0.06f);
        float border = Math.max(2f, s * 0.06f);

        // ---- Shape phase: backgrounds, fallback colours, active frames ----
        boolean wasBatchActive = batch.isDrawing();
        if (wasBatchActive) batch.end();
        shapeRenderer.setProjectionMatrix(batch.getProjectionMatrix());
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < n; i++) {
            HUDSlot slot = slots.get(i);
            float x = horizontal ? startX + i * (s + gap) : startX;
            float y = horizontal ? startY : startY - i * (s + gap);

            shapeRenderer.setColor(backgroundColor);
            shapeRenderer.rect(x, y, s, s);

            if (slot.texture == null && slot.fallbackColor != null) {
                shapeRenderer.setColor(slot.fallbackColor);
                shapeRenderer.rect(x + pad, y + pad, s - 2 * pad, s - 2 * pad);
            }

            if (slot.active) {
                shapeRenderer.setColor(activeHighlightColor);
                shapeRenderer.rect(x, y + s - border, s, border);          // top
                shapeRenderer.rect(x, y, s, border);                       // bottom
                shapeRenderer.rect(x, y, border, s);                       // left
                shapeRenderer.rect(x + s - border, y, border, s);          // right
            }
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        if (wasBatchActive) batch.begin();

        // ---- Batch phase: icons, labels, counts, numbers ----
        float fontScale = s / 110f;
        for (int i = 0; i < n; i++) {
            HUDSlot slot = slots.get(i);
            float x = horizontal ? startX + i * (s + gap) : startX;
            float y = horizontal ? startY : startY - i * (s + gap);

            if (slot.texture != null) {
                batch.setColor(iconTint);
                batch.draw(slot.texture, x + pad, y + pad, s - 2 * pad, s - 2 * pad);
                batch.setColor(Color.WHITE);
            } else if (slot.fallbackColor == null && slot.label != null) {
                font.getData().setScale(fontScale);
                font.setColor(Color.WHITE);
                glyph.setText(font, slot.label);
                font.draw(batch, slot.label, x + (s - glyph.width) / 2f, y + (s + glyph.height) / 2f);
                font.getData().setScale(1f);
            }

            if (showIndex && slot.number > 0) {
                font.getData().setScale(fontScale);
                font.setColor(Color.WHITE);
                font.draw(batch, String.valueOf(slot.number), x + pad, y + s - pad);
                font.getData().setScale(1f);
            }

            if (showCount && slot.count > 0) {
                String c = "x" + slot.count;
                font.getData().setScale(fontScale * 2f); // count is emphasised over index/label
                glyph.setText(font, c);
                font.setColor(Color.WHITE);
                font.draw(batch, c, x + s - pad - glyph.width, y + glyph.height + pad);
                font.getData().setScale(1f);
            }
        }
        font.setColor(Color.WHITE);
    }

    /** Build the slot list for the current data source. Package-private for testing. */
    List<HUDSlot> buildSlots(Entity player) {
        List<HUDSlot> out = new ArrayList<>();
        if (player == null) return out;
        InventoryComponent inv = entityManager.getComponent(player, InventoryComponent.class);
        if (inv == null) return out;

        switch (dataSource == null ? "" : dataSource) {
            case "player.weapons":
                for (int i = 0; i < inv.weapons.size(); i++) {
                    WeaponComponent w = inv.weapons.get(i);
                    HUDSlot slot = new HUDSlot();
                    slot.texture = textureFor(w.iconPath);
                    if (slot.texture == null) slot.texture = textureFor(defaultIcon);
                    slot.count = w.magazineAmmo;
                    slot.active = (i == inv.currentWeaponIndex);
                    slot.number = i + 1;
                    slot.label = w.name;
                    out.add(slot);
                    if (maxSlots > 0 && out.size() >= maxSlots) break;
                }
                break;
            case "player.items":
                for (int i = 0; i < inv.items.size(); i++) {
                    UsableItemComponent it = inv.items.get(i);
                    HUDSlot slot = new HUDSlot();
                    slot.texture = textureFor(it.icon);
                    slot.fallbackColor = parseColorOrNull(it.color);
                    if (slot.texture == null && slot.fallbackColor == null) slot.texture = textureFor(defaultIcon);
                    slot.count = inv.usableCountFor(it);
                    slot.active = (i == inv.currentItemIndex);
                    slot.number = i + 1;
                    slot.label = it.name;
                    out.add(slot);
                    if (maxSlots > 0 && out.size() >= maxSlots) break;
                }
                break;
            case "player.ammo":
                for (Map.Entry<String, Integer> e : inv.ammoCounts.entrySet()) {
                    if (e.getValue() == null || e.getValue() <= 0) continue;
                    HUDSlot slot = new HUDSlot();
                    slot.label = shortAmmo(e.getKey());
                    slot.count = e.getValue();
                    out.add(slot);
                    if (maxSlots > 0 && out.size() >= maxSlots) break;
                }
                break;
            default:
                break;
        }
        return out;
    }

    private Texture textureFor(String iconPath) {
        if (iconPath == null || iconPath.isEmpty()) return null;
        if (textureCache.containsKey(iconPath)) return textureCache.get(iconPath);

        String resolved = iconPath;
        if (!iconPath.contains("assets/")) {
            resolved = assetService.resolveUIAsset(iconPath);
            if (resolved == null) resolved = assetService.resolveUIAsset("icons/" + iconPath);
        }
        Texture tex = resolved != null ? assetService.getTexture(resolved) : null;
        textureCache.put(iconPath, tex);
        return tex;
    }

    private static Color parseColorOrNull(String hex) {
        if (hex == null || hex.isEmpty()) return null;
        try {
            return Color.valueOf(hex);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String shortAmmo(String ammoId) {
        if (ammoId == null || ammoId.isEmpty()) return "";
        String head = ammoId.split("_")[0];
        return (head.length() > 4 ? head.substring(0, 4) : head).toUpperCase();
    }

    public void clearCache() {
        textureCache.clear();
    }
}
