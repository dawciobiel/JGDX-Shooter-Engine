package pl.shooter.engine.input;

import java.util.List;

import org.junit.jupiter.api.Test;

import pl.shooter.engine.config.models.InputConfig;

import static org.junit.jupiter.api.Assertions.*;

class ControlsLegendTest {

    private InputMapper defaultMapper() {
        return new InputMapper(new InputConfig(), null);
    }

    @Test
    void testGetKeysForReturnsBoundCodes() {
        InputMapper mapper = defaultMapper();
        assertEquals(List.of(131), mapper.getKeysFor(GameAction.HELP), "HELP defaults to F1 (131)");
        assertTrue(mapper.getKeysFor(GameAction.MOVE_UP).contains(51), "MOVE_UP includes W (51)");
    }

    @Test
    void testKeysFormatsRealBindings() {
        InputMapper mapper = defaultMapper();
        assertEquals("F1", ControlsLegend.keys(mapper, GameAction.HELP));
        // MOVE_UP is bound to W + the Up arrow key; the arrow becomes the ˄ arrowhead, joined with ", ".
        assertEquals("W, ˄", ControlsLegend.keys(mapper, GameAction.MOVE_UP));
    }

    @Test
    void testMouseFormatsShootButton() {
        InputMapper mapper = defaultMapper();
        assertEquals("LPM", ControlsLegend.mouse(mapper, GameAction.SHOOT), "SHOOT defaults to the left mouse button");
    }

    @Test
    void testUnboundActionRendersDash() {
        // No mouse button is bound to RELOAD, so the mouse legend is a dash.
        InputMapper mapper = defaultMapper();
        assertEquals("—", ControlsLegend.mouse(mapper, GameAction.RELOAD));
    }
}
