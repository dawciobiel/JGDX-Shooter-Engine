package pl.shooter.tools.inspector.util;

import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Renders relative paths independently of the operating-system separator, so
 * generated metadata is identical on every platform (e.g. no Windows
 * backslashes leaking into the output).
 */
public final class PathFormat {

    private PathFormat() {
    }

    /** Joins the path name elements with forward slashes. */
    public static String toSlashPath(Path relative) {
        return join(relative, "/");
    }

    /** Joins the path name elements into a dotted package name. */
    public static String toPackageName(Path relative) {
        return join(relative, ".");
    }

    private static String join(Path relative, String separator) {
        return StreamSupport.stream(relative.spliterator(), false)
                .map(Path::toString)
                .collect(Collectors.joining(separator));
    }
}
