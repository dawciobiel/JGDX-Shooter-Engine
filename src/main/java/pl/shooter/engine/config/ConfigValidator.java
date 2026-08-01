package pl.shooter.engine.config;

import com.electronwill.nightconfig.core.ConfigSpec;
import java.util.Arrays;

/**
 * Defines validation rules for engine configurations.
 */
public class ConfigValidator {

    public static ConfigSpec getEngineSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("version", "1.0.0");
        spec.define("data.paths.assetsRoot", "assets");
        spec.define("data.paths.entities", "entities");
        spec.define("data.paths.world", "world");
        spec.define("data.paths.ui", "ui");
        spec.define("data.paths.audio", "audio");
        spec.define("data.paths.shaders", "shaders");
        spec.define("data.paths.fonts", "fonts");
        spec.define("data.paths.configs", "data/configs");
        
        spec.define("data.debug.showHitboxes", false);
        spec.define("data.debug.showFps", false);
        spec.define("data.debug.showPaths", false);
        spec.define("data.debug.showEnemySight", false);
        spec.define("data.debug.showProfiler", false);
        // Without this line the key is deleted by correct() before Jackson sees it, so
        // logPlayerStats = true in engine.toml had no effect at all: the model kept its compiled
        // default of false. See docs/tasks.md — the same is still true of minEmptyClickDelay and
        // forceRendererMode, and of most keys in the other four TOML specs.
        spec.define("data.debug.logPlayerStats", false);
        spec.define("data.debug.startMap", "rocket_test");
        
        spec.define("data.performance.targetFps", 60);
        spec.define("data.performance.maxGlobalEntities", 100);
        spec.define("data.combat.minEmptyClickDelay", 0.250);
        spec.define("data.rendererMode", "SPRITE");
        return spec;
    }

    public static ConfigSpec getRenderingSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("version", "1.0.0");
        spec.define("screen.width", 1024);
        spec.define("screen.height", 768);
        spec.define("screen.fullscreen", false);
        spec.define("screen.ui.useCustomCursor", true);
        spec.define("screen.ui.cursorImagePath", "assets/ui/crosshairs/image0000.png");
        spec.define("screen.ui.defaultCrosshair", "assets/ui/crosshairs/image0000.png");
        spec.define("screen.ui.defaultWeaponIconPath", "assets/ui/icons/default.png");
        spec.define("screen.ui.crosshairSize", 32.0);
        spec.define("screen.ui.cursorSize", 32.0);
        spec.define("screen.ui.crosshairColor", "#FFFFFF");
        spec.define("screen.ui.hudBackgroundColor", "#333333AA");
        spec.define("screen.ui.dialogueFontPath", "assets/data/fonts/Noto_Sans/static/NotoSans-Regular.ttf");
        spec.define("screen.ui.crosshairMap.default", "assets/ui/crosshairs/image0000.png");
        spec.define("screen.ambientColor.r", 1.0);
        spec.define("screen.ambientColor.g", 1.0);
        spec.define("screen.ambientColor.b", 1.0);
        spec.define("screen.ambientColor.a", 1.0);
        spec.define("screen.ambientColor.brightness", 1.0);
        return spec;
    }

    public static ConfigSpec getPhysicsSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("version", "1.0.0");
        spec.define("data.gravity", 0.0);
        spec.define("data.friction", 0.8);
        spec.define("data.restitution", 0.2);
        spec.define("data.pushForceMultiplier", 1.0);
        spec.define("data.baseKnockbackForce", 400.0);
        spec.define("data.knockbackDamping", 0.9);
        return spec;
    }

    /**
     * Spec for data/configs/audio.toml — the relative loudness of each kind of sound.
     * <p>
     * Every key has to be listed here as well as on {@code AudioConfig.WeightsConfig}: NightConfig's
     * {@code correct()} drops entries the spec does not declare, so a weight present in the file and
     * missing from this method would be read as absent and quietly fall back to the compiled default.
     * {@code AudioConfigTest} walks the TOML and fails on any key that is not on both sides.
     * <p>
     * The defaults given here are only what {@code correct()} substitutes for a malformed entry; the
     * values that actually ship are in the TOML, and the model's field initialisers are what applies
     * if the file cannot be read at all.
     */
    public static ConfigSpec getAudioSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("version", "1.0.0");
        spec.define("data.weights.death", 0.8);
        spec.define("data.weights.taunt", 0.8);
        spec.define("data.weights.explosion", 0.8);
        spec.define("data.weights.melee", 0.7);
        spec.define("data.weights.hit", 0.6);
        spec.define("data.weights.idle", 0.6);
        spec.define("data.weights.pickup", 0.5);
        spec.define("data.weights.reload", 0.5);
        spec.define("data.weights.shoot", 0.4);
        spec.define("data.weights.walk", 0.4);
        spec.define("data.weights.sustained", 0.4);
        spec.define("data.weights.shootDefault", 0.3);
        spec.define("data.weights.empty", 0.3);
        spec.define("data.weights.weaponIdle", 0.2);
        return spec;
    }

    /**
     * Spec for data/configs/input.toml — the player's key overrides.
     * <p>
     * Only five keys used to be declared here, so {@code correct()} deleted the other 21 and the file
     * could rebind nothing but movement and the fire button. Completing it revealed one genuine
     * mistake in the file: {@code reloadKeys = [19]}, where 19 is {@code Input.Keys.UP} — the arrow
     * that already moves the player. It had been harmless only because the key never survived; it is
     * now 46 ({@code R}), matching input.json and the compiled default.
     */
    public static ConfigSpec getInputSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("version", "1.0.0");
        spec.define("data.moveUpKeys", Arrays.asList(51, 19));
        spec.define("data.moveDownKeys", Arrays.asList(47, 20));
        spec.define("data.moveLeftKeys", Arrays.asList(29, 21));
        spec.define("data.moveRightKeys", Arrays.asList(32, 22));
        spec.define("data.prevWeaponKeys", Arrays.asList(45));
        spec.define("data.nextWeaponKeys", Arrays.asList(33));
        spec.define("data.reloadKeys", Arrays.asList(46));
        spec.define("data.interactKeys", Arrays.asList(34));
        spec.define("data.pickupItemKeys", Arrays.asList(35));
        spec.define("data.dropItemKeys", Arrays.asList(36));
        spec.define("data.useItemKeys", Arrays.asList(31));
        spec.define("data.itemNextKeys", Arrays.asList(52));
        spec.define("data.pauseKeys", Arrays.asList(111));
        spec.define("data.restartKeys", Arrays.asList(62));
        spec.define("data.helpKeys", Arrays.asList(131));
        spec.define("data.weapon1Keys", Arrays.asList(8));
        spec.define("data.weapon2Keys", Arrays.asList(9));
        spec.define("data.weapon3Keys", Arrays.asList(10));
        spec.define("data.weapon4Keys", Arrays.asList(11));
        spec.define("data.weapon5Keys", Arrays.asList(12));
        spec.define("data.weapon6Keys", Arrays.asList(13));
        spec.define("data.weapon7Keys", Arrays.asList(14));
        spec.define("data.weapon8Keys", Arrays.asList(15));
        spec.define("data.weapon9Keys", Arrays.asList(16));
        spec.define("data.weapon0Keys", Arrays.asList(7));
        spec.define("data.shootButtons", Arrays.asList(0));
        return spec;
    }
}
