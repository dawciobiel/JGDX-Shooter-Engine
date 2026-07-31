package pl.shooter.engine.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the end-of-run summary text. The point of these tests is the parity ones at the bottom:
 * the bug they exist to prevent was not a wrong string but a missing one — dying showed a bare
 * "GAME OVER! Press SPACE to restart" while finishing a map showed score, kills and accuracy, and
 * nothing anywhere noticed the two endings had drifted apart.
 */
class RunSummaryTest {

    @Test
    void theDeathScreenReportsTheRunsNumbers() {
        String summary = RunSummary.gameOver(1250, 17, 63);

        assertEquals("""
                GAME OVER!

                Score: 1250
                Kills: 17   Accuracy: 63%

                Press SPACE to restart""", summary);
    }

    @Test
    void clearingAMapKeepsItsOwnHeaderAndFooter() {
        String summary = RunSummary.mapCompleted(false, 400, 5, 80);

        assertEquals("""
                MAP COMPLETE!

                Score: 400
                Kills: 5   Accuracy: 80%

                Press SPACE to continue""", summary);
    }

    @Test
    void theLastMapSaysTheRunIsOverNotThatAnotherFollows() {
        assertTrue(RunSummary.mapCompleted(true, 0, 0, 0).startsWith("GAME COMPLETE!"));
        assertTrue(RunSummary.mapCompleted(false, 0, 0, 0).startsWith("MAP COMPLETE!"));
    }

    @Test
    void everyEndingReportsEveryNumber() {
        // Parity, stated as a property rather than by comparing the two strings: whichever way a run
        // ends, all three figures have to be on screen. A future ending added without them fails here.
        for (String summary : new String[]{
                RunSummary.gameOver(7, 3, 42),
                RunSummary.mapCompleted(false, 7, 3, 42),
                RunSummary.mapCompleted(true, 7, 3, 42)}) {
            assertTrue(summary.contains("Score: 7"), "no score in: " + summary);
            assertTrue(summary.contains("Kills: 3"), "no kill count in: " + summary);
            assertTrue(summary.contains("Accuracy: 42%"), "no accuracy in: " + summary);
        }
    }

    @Test
    void everyEndingLaysTheNumbersOutIdentically() {
        // Same body, only the first and last lines differ. This is what makes the two screens read as
        // one thing; if a header ever grows a line, this catches the layouts diverging.
        String death = RunSummary.gameOver(9, 2, 50);
        String cleared = RunSummary.mapCompleted(false, 9, 2, 50);

        assertEquals(middleLines(death), middleLines(cleared));
    }

    @Test
    void aRunWithNothingAchievedStillProducesAFullSummary() {
        // PlayState falls back to zeros when the player entity or its components are gone, which is
        // exactly the state a death can leave behind. Zeros must still render as a summary.
        String summary = RunSummary.gameOver(0, 0, 0);

        assertTrue(summary.contains("Score: 0"));
        assertTrue(summary.contains("Kills: 0   Accuracy: 0%"));
        assertTrue(summary.endsWith("Press SPACE to restart"));
    }

    /** Everything between the header and the "press a key" footer. */
    private static String middleLines(String summary) {
        String[] lines = summary.split("\n");
        StringBuilder middle = new StringBuilder();
        for (int i = 1; i < lines.length - 1; i++) {
            middle.append(lines[i]).append('\n');
        }
        return middle.toString();
    }
}
