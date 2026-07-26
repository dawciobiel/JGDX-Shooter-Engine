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
        return codes.stream().map(ControlsLegend::keyName).collect(Collectors.joining(", "));
    }

    /** Bound mouse buttons for the action as an "LPM/PPM"-style string, or "—" when unbound. */
    public static String mouse(InputMapper mapper, GameAction action) {
        List<Integer> buttons = mapper.getMouseButtonsFor(action);
        if (buttons.isEmpty()) return "—";
        return buttons.stream().map(ControlsLegend::mouseName).collect(Collectors.joining(", "));
    }

    /**
     * Human key name; arrow keys become directional arrowheads (˄ ˅ ˂ ˃) that the bundled font
     * renders, so they show as arrows on every OS (the glyph comes from the .ttf, not the OS).
     */
    private static String keyName(int code) {
        return switch (code) {
            case Input.Keys.UP -> "˄";
            case Input.Keys.DOWN -> "˅";
            case Input.Keys.LEFT -> "˂";
            case Input.Keys.RIGHT -> "˃";
            default -> Input.Keys.toString(code);
        };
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
