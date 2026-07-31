package pl.shooter.engine.hud;

/**
 * Builds the persistent centre-screen summary shown when a run ends, whichever way it ended: the
 * player cleared the map, finished the last one, or died.
 * <p>
 * The text lives here rather than inside {@code PlayState} for one reason: {@code PlayState} needs a
 * real OpenGL context to exist (it constructs a {@code SpriteBatch}), so nothing in it can be
 * covered by a test, and the game-over screen went without its numbers for a long time precisely
 * because no test ever looked at it. Pure string assembly is testable, and the two endings are built
 * side by side here so one cannot quietly drift away from the other.
 * <p>
 * The wording is hard-coded English, matching the rest of the summary as it stood before. Routing
 * these strings through {@code I18nService} is a separate job — the help overlay is hard-coded
 * Polish, so the inconsistency is older and wider than this class.
 */
public final class RunSummary {

    private RunSummary() {
    }

    /**
     * Summary for a map the player finished alive.
     *
     * @param finalMap {@code true} when no map follows, which makes this the end of the whole run
     */
    public static String mapCompleted(boolean finalMap, int score, int kills, int accuracyPercent) {
        return body(finalMap ? "GAME COMPLETE!" : "MAP COMPLETE!", score, kills, accuracyPercent,
                "Press SPACE to continue");
    }

    /** Summary for a run that ended with the player's death. */
    public static String gameOver(int score, int kills, int accuracyPercent) {
        return body("GAME OVER!", score, kills, accuracyPercent, "Press SPACE to restart");
    }

    /**
     * The shared shape: header, a blank line, the numbers, a blank line, what key to press. Every
     * ending reads identically, so the player does not have to re-find the score depending on how
     * the run stopped.
     */
    private static String body(String header, int score, int kills, int accuracyPercent, String footer) {
        return header
                + "\n\nScore: " + score
                + "\nKills: " + kills + "   Accuracy: " + accuracyPercent + "%"
                + "\n\n" + footer;
    }
}
