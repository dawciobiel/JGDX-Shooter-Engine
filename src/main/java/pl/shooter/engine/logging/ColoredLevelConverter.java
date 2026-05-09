package pl.shooter.engine.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.pattern.ClassicConverter;

/**
 * Custom Logback converter for ANSI colored log levels.
 */
public class ColoredLevelConverter extends ClassicConverter {
    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String YELLOW = "\u001B[33m";
    private static final String GREEN = "\u001B[32m";
    private static final String GRAY = "\u001B[1;30m";
    private static final String CYAN = "\u001B[36m";

    @Override
    public String convert(ILoggingEvent event) {
        Level level = event.getLevel();
        String color = switch (level.toInt()) {
            case Level.ERROR_INT -> RED;
            case Level.WARN_INT -> YELLOW;
            case Level.INFO_INT -> GREEN;
            case Level.DEBUG_INT -> GRAY;
            default -> CYAN;
        };
        return color + String.format("%-5s", level.toString()) + RESET;
    }
}
