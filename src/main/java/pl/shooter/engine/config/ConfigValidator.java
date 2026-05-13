package pl.shooter.engine.config;

import com.electronwill.nightconfig.core.ConfigSpec;

/**
 * Defines validation rules for engine configurations.
 */
public class ConfigValidator {

    public static ConfigSpec getEngineSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("version", 1);
        spec.define("data.paths.assetsRoot", "assets");
        spec.define("data.paths.configs", "data/configs");
        spec.define("data.performance.targetFps", 60);
        return spec;
    }

    public static ConfigSpec getRenderingSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("version", 1);
        spec.define("screen.width", 1024);
        spec.define("screen.height", 768);
        spec.define("screen.fullscreen", false);
        return spec;
    }

    public static ConfigSpec getPhysicsSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("data.gravity", 0.0);
        return spec;
    }

    public static ConfigSpec getInputSpec() {
        ConfigSpec spec = new ConfigSpec();
        spec.define("data.moveUpKeys", java.util.Arrays.asList(51, 19));
        return spec;
    }
}
