package pl.shooter.engine.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Centralized logging access for engine subsystems.
 */
public class EngineLoggers {
    public static final Logger ENGINE = LoggerFactory.getLogger("engine");
    public static final Logger ECS = LoggerFactory.getLogger("ecs");
    public static final Logger PHYSICS = LoggerFactory.getLogger("physics");
    public static final Logger RENDER = LoggerFactory.getLogger("render");
    public static final Logger NET = LoggerFactory.getLogger("net");
    public static final Logger ASSET = LoggerFactory.getLogger("asset");
    public static final Logger COMBAT = LoggerFactory.getLogger("combat");
}
