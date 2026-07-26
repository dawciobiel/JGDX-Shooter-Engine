package pl.shooter.engine.input;

import java.util.List;
import java.util.stream.Collectors;

import com.badlogic.gdx.Input;

/**
 * Formats the <em>real</em> bindings from an {@link InputMapper} into human-readable key
 * names for a controls legend / help overlay. Engine-side (key-name formatting only); the
 * caller composes the layout and supplies labels, so wording and localisation stay in game
 * code. Not called per frame — safe to use streams.
 */
public final class ControlsLegend {
    private ControlsLegend() {}

    /** Bound keyboard keys for the action as a "W/Up"-style string, or "—" when unbound. */
    public static String keys(InputMapper mapper, GameAction action) {
        List<Integer> codes = mapper.getKeysFor(action);
        if (codes.isEmpty()) return "—";
        return codes.stream().map(Input.Keys::toString).collect(Collectors.joining("/"));
    }

    /** Bound mouse buttons for the action as an "LPM/PPM"-style string, or "—" when unbound. */
    public static String mouse(InputMapper mapper, GameAction action) {
        List<Integer> buttons = mapper.getMouseButtonsFor(action);
        if (buttons.isEmpty()) return "—";
        return buttons.stream().map(ControlsLegend::mouseName).collect(Collectors.joining("/"));
    }

    private static String mouseName(int button) {
        return switch (button) {
            case Input.Buttons.LEFT -> "LPM";
            case Input.Buttons.RIGHT -> "PPM";
            case Input.Buttons.MIDDLE -> "ŚPM";
            default -> "Mysz" + button;
        };
    }
}
