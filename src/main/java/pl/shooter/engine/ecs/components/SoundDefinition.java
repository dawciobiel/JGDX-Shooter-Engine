package pl.shooter.engine.ecs.components;

import com.badlogic.gdx.math.MathUtils;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.ArrayList;
import java.util.List;

/**
 * One sound action of an entity: the recordings to choose from, and the state needed to choose well.
 * <p>
 * Several recordings of the same action are the standard cure for the machine-gun effect — the same
 * file played repeatedly reads as mechanical, and with many units on screen as one source in an echo.
 * Middleware calls this a random container (FMOD, Wwise), Unreal a {@code Random} node in a
 * {@code SoundCue}, Godot an {@code AudioStreamRandomizer}.
 * <p>
 * Paths are used <b>literally</b>: {@code SoundSystem} hands them straight to
 * {@code Gdx.files.internal}, with no resolver in between, so each one has to include the
 * {@code assets/} prefix. See docs/system-dzwieku.md for why this differs from every other audio
 * field.
 */
public class SoundDefinition {

    /** Recordings to choose between; a single-element list is the normal case. */
    public List<String> paths = new ArrayList<>();

    /**
     * How far the playback rate may wander from the recording, as a fraction: {@code 0.08} means
     * ±8%. Zero keeps the recorded pitch, which is why it is the default — declaring nothing changes
     * nothing.
     * <p>
     * This is the cheapest way to stop repetition from sounding mechanical, and it works even with a
     * single recording, so it complements {@link #paths} rather than competing with it. Keep it small:
     * beyond roughly ±10% a voice starts sounding like a different creature.
     */
    public float pitchVariation = 0f;

    /** Which variant {@link #pick()} returned last, so it is not repeated back to back. */
    @JsonIgnore
    private int lastIndex = -1;

    public SoundDefinition() {}

    public SoundDefinition(String... paths) {
        for (String p : paths) this.paths.add(p);
    }

    /**
     * Picks the recording to play, never returning the same variant twice in a row.
     * <p>
     * Pure randomness is not enough here: it repeats often enough to be noticed, which is the very
     * thing variants exist to avoid. State lives in the component, and components are rebuilt per
     * entity by {@code PrefabEntityBuilder}, so two units do not share a history.
     *
     * @return the chosen path, or {@code null} when no recording is declared
     */
    public String pick() {
        if (paths.isEmpty()) return null;
        if (paths.size() == 1) return paths.get(0);

        int index;
        do {
            index = MathUtils.random(paths.size() - 1);
        } while (index == lastIndex);

        lastIndex = index;
        return paths.get(index);
    }

    /**
     * Playback rate for this play, drawn fresh each time from {@code 1 ± pitchVariation}.
     *
     * @return {@code 1} when no variation is declared, so callers can pass the result unconditionally
     */
    public float rollPitch() {
        if (pitchVariation <= 0f) return 1f;
        return 1f + MathUtils.random(-pitchVariation, pitchVariation);
    }
}
