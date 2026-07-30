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

    /**
     * Probability in {@code [0, 1]} that the action makes a sound at all. {@code 1} always plays,
     * which is why it is the default.
     * <p>
     * Not every occurrence of an action needs to be heard. A creature that vocalises on every single
     * swing sounds like a machine; one that vocalises on two swings in three sounds alive. This is the
     * cheapest way to break up a regular cadence, and unlike {@link #minInterval} it stays random even
     * when the action fires at irregular times.
     */
    public float chance = 1f;

    /**
     * Shortest gap in seconds between two plays of this action <b>on this entity</b>. Zero imposes no
     * limit, which is the default.
     * <p>
     * This guards against an action firing faster than a sound can be perceived as separate: a zombie
     * under automatic fire takes a hit every few frames, and without a floor its grunt stacks into a
     * buzz. Being per-entity, it does not limit how many units may be heard at once — that is a
     * separate concern, see docs/system-dzwieku.md.
     */
    public float minInterval = 0f;

    /**
     * Longest gap in seconds for an action that <b>schedules itself</b> rather than reacting to an
     * event. Setting it turns the declaration into a repeating one: the sound plays again after a wait
     * drawn fresh from {@code [minInterval, maxInterval]}, driven by {@link #isDue(float)}.
     * <p>
     * Zero — the default — means the action is event-driven and never plays on its own.
     * <p>
     * A randomised wait is what {@link #chance} cannot substitute for here. A creature's idle grunt is
     * evaluated every frame, and at 60 fps a probability per frame collapses to "plays almost
     * immediately, every time the floor expires": the cadence ends up fixed no matter what the
     * probability is. Only drawing the interval itself makes the rhythm irregular. Same pattern as
     * {@code soundscape.randomEvents} in {@code AmbientSoundSystem}.
     */
    public float maxInterval = 0f;

    /**
     * Most instances of this action that may be audible <b>in the whole scene</b> at once. Zero — the
     * default — imposes no limit.
     * <p>
     * This is the one limit that is <b>not</b> per entity, and that is the point: twenty zombies each
     * allowed two moans would be forty moans. {@link #minInterval} stops one creature from repeating
     * itself; this stops a crowd from becoming noise. The budget is therefore shared by every entity
     * declaring the same recordings, which is what a shared template naturally produces.
     * <p>
     * Enforced by {@code SoundSystem}, which needs each clip's length to know what is still playing —
     * see {@code WavDuration} for why that has to be read out of the file header.
     */
    public int maxConcurrent = 0;

    /**
     * Loudness of this action relative to the weight {@code SoundSystem} gives it, as a multiplier;
     * {@code 1} leaves it alone, which is why it is the default.
     * <p>
     * Exists so that "too quiet" is a configuration change rather than a recompile. The per-action
     * weights in {@code SoundSystem} set how much an action matters against the others — a death
     * against a footstep — and are tuned once; this is the per-entity correction on top, for when a
     * particular recording sits too low or too high inside that weight. The alternative, editing the
     * recordings, spends their headroom and cannot be undone without re-cutting them.
     * <p>
     * The final volume is clamped to 1: libGDX rejects anything above it, and silently, so a value of
     * 4 here would not fail — it would just stop getting louder.
     */
    public float volume = 1f;

    /** Which variant {@link #pick()} returned last, so it is not repeated back to back. */
    @JsonIgnore
    private int lastIndex = -1;

    /** When {@link #shouldPlay(float)} last allowed a play; negative means never. */
    @JsonIgnore
    private float lastPlayTime = -1f;

    /** When the next self-scheduled play is due; negative means no wait has been drawn yet. */
    @JsonIgnore
    private float nextPlayTime = -1f;

    public SoundDefinition() {}

    public SoundDefinition(String... paths) {
        for (String p : paths) this.paths.add(p);
    }

    /**
     * Decides whether this play happens, applying {@link #minInterval} first and then {@link #chance}.
     * <p>
     * Records the time as a side effect, so it must be called exactly once per attempt and its result
     * acted on. That is deliberate: splitting it into a query plus a {@code markPlayed} call would mean
     * a caller who forgets the second half silently disables {@code minInterval}, and a limit that
     * quietly stops limiting is the failure mode this audio work has spent most of its time removing.
     * <p>
     * A suppressed play does not move the clock — the interval measures from the last sound actually
     * heard, which is what "at most one every N seconds" means to whoever set the number.
     *
     * @param now seconds since the system started, monotonically increasing
     */
    public boolean shouldPlay(float now) {
        if (minInterval > 0f && lastPlayTime >= 0f && now - lastPlayTime < minInterval) return false;
        if (chance < 1f && MathUtils.random() >= chance) return false;

        lastPlayTime = now;
        return true;
    }

    /**
     * Whether a self-scheduling action is due, for callers that poll every frame. Returns {@code false}
     * for an event-driven declaration, so polling every {@code SoundDefinition} is harmless.
     * <p>
     * The first call only draws the wait and returns {@code false} — a freshly spawned creature stays
     * quiet for a moment instead of vocalising the instant it appears, which also stops a group that
     * spawns together from grunting in unison.
     * <p>
     * {@link #chance} still applies on top: when the wait expires the sound may be skipped, and the next
     * wait is drawn either way, so it thins out the vocalisations rather than delaying them. Ignoring it
     * here would leave a declared value doing nothing.
     *
     * @param now seconds since the system started, monotonically increasing
     */
    public boolean isDue(float now) {
        return isDue(now, 1f);
    }

    /**
     * As {@link #isDue(float)}, but with the wait compressed or stretched by {@code rate}.
     * <p>
     * This is what makes footsteps follow the legs. A fixed interval gives one rhythm at every speed, so
     * sneaking and sprinting sound identical — the objection that kept {@code WALK} out of the earlier
     * cadence work. Dividing the drawn wait by the entity's speed relative to its own {@code baseSpeed}
     * removes it for the price of one multiplication, with no extra field to configure: the declared
     * interval is simply what the cadence is at normal speed.
     *
     * @param rate speed relative to normal; {@code 1} leaves the declared interval alone, {@code 0.5}
     *             doubles it. Clamped to a sane band, so a knockback spike cannot machine-gun the sound
     *             and a crawl cannot silence it for a minute
     */
    public boolean isDue(float now, float rate) {
        if (maxInterval <= 0f || paths.isEmpty()) return false;

        if (nextPlayTime < 0f) {
            scheduleNext(now, rate);
            return false;
        }
        if (now < nextPlayTime) return false;

        scheduleNext(now, rate);
        return chance >= 1f || MathUtils.random() < chance;
    }

    /** Bounds on {@code rate}, so an extreme velocity cannot turn a cadence into a buzz or a silence. */
    private static final float MIN_RATE = 0.25f;
    private static final float MAX_RATE = 3f;

    private void scheduleNext(float now, float rate) {
        float wait = MathUtils.random(Math.min(minInterval, maxInterval), maxInterval);
        nextPlayTime = now + wait / MathUtils.clamp(rate, MIN_RATE, MAX_RATE);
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
