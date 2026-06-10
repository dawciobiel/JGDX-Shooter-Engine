package pl.shooter.engine.config;

import com.electronwill.nightconfig.core.ConfigSpec;
import java.util.Arrays;

/**
 * Defines validation rules for engine configurations.
 */
public class ConfigValidator {

    public static ConfigSpec getEngineSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("version", 1);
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
        spec.define("data.debug.startMap", "rocket_test");
        
        spec.define("data.performance.targetFps", 60);
        spec.define("data.performance.maxGlobalEntities", 100);
        spec.define("data.rendererMode", "SPRITE");
        return spec;
    }

    public static ConfigSpec getRenderingSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("version", 1);
        spec.define("screen.width", 1024);
        spec.define("screen.height", 768);
        spec.define("screen.fullscreen", false);
        spec.define("screen.ui.useCustomCursor", true);
        spec.define("screen.ui.cursorImagePath", "crosshairs/image0000.png");
        spec.define("screen.ui.defaultCrosshair", "crosshairs/image0000.png");
        spec.define("screen.ui.defaultWeaponIconPath", "icons/weapon_default.png");
        spec.define("screen.ui.crosshairSize", 32.0);
        spec.define("screen.ui.cursorSize", 32.0);
        spec.define("screen.ui.crosshairColor", "#FFFFFF");
        return spec;
    }

    public static ConfigSpec getPhysicsSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("data.gravity", 0.0);
        spec.define("data.baseKnockbackForce", 400.0);
        spec.define("data.knockbackDamping", 0.9);
        return spec;
    }

    public static ConfigSpec getInputSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("data.moveUpKeys", Arrays.asList(51, 19));
        spec.define("data.moveDownKeys", Arrays.asList(47, 20));
        spec.define("data.moveLeftKeys", Arrays.asList(29, 21));
        spec.define("data.moveRightKeys", Arrays.asList(32, 22));
        spec.define("data.shootButtons", Arrays.asList(0));
        return spec;
    }
}
