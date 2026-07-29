package pl.shooter.engine.assets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manages sound effects and background music.
 * Tracks instances via unique ID for debugging.
 */
public class AudioService {
    private final String serviceId;
    private final Map<String, Sound> sounds = new HashMap<>();

    /**
     * How long each loaded sound plays for, read once from the WAV header. libGDX's {@code Sound} has
     * no duration getter, so without this the engine cannot tell how many instances are still audible
     * — see {@link WavDuration}.
     */
    private final Map<String, Float> durations = new HashMap<>();

    public AudioService() {
        this.serviceId = UUID.randomUUID().toString().substring(0, 8);
        Gdx.app.debug("AudioService", "[" + serviceId + "] Created new instance");
    }

    public void loadSound(String path) {
        if (path == null || sounds.containsKey(path)) return;
        
        try {
            if (Gdx.files.internal(path).exists()) {
                sounds.put(path, Gdx.audio.newSound(Gdx.files.internal(path)));
                durations.put(path, WavDuration.seconds(Gdx.files.internal(path).read()));
            } else {
                Gdx.app.error("AudioService", "[" + serviceId + "] Sound file missing: " + path);
            }
        } catch (Exception e) {
            Gdx.app.error("AudioService", "[" + serviceId + "] CRITICAL ERROR loading sound: " + path, e);
        }
    }

    public long playSound(String path, float volume) {
        return playSound(path, volume, 1f);
    }

    /**
     * Plays a one-shot at the given playback rate. A pitch slightly off 1 is the standard cure for the
     * machine-gun effect — the same recording fired repeatedly, or by many entities at once, stops
     * reading as one source. Cheap enough to use everywhere: libGDX resamples on playback, so there is
     * no second copy of the clip.
     *
     * @param pitch playback rate; {@code 1} is the recorded pitch, {@code 0.5} an octave down,
     *              {@code 2} an octave up (the range libGDX accepts)
     */
    public long playSound(String path, float volume, float pitch) {
        if (path == null) return -1;
        Sound s = getOrLoadSound(path);
        if (s == null) {
            Gdx.app.error("AudioService", "[" + serviceId + "] Cannot play sound, asset not found: " + path);
            return -1;
        }
        // Pan 0 is dead centre; the engine has no spatialisation yet — see docs/system-dzwieku.md.
        return s.play(volume, pitch, 0f);
    }

    public long playLoop(String path, float volume) {
        if (path == null) return -1;
        Sound s = getOrLoadSound(path);
        if (s == null) {
            Gdx.app.error("AudioService", "[" + serviceId + "] Cannot loop sound, asset not found: " + path);
            return -1;
        }
        Gdx.app.debug("AudioService", "[" + serviceId + "] Starting loop: " + path);
        return s.loop(volume);
    }

    /**
     * Changes the volume of an already playing instance — used by looping ambience whose loudness
     * follows game state (weather intensity), so it does not have to be restarted to get louder.
     */
    public void setInstanceVolume(String path, long soundId, float volume) {
        Sound s = sounds.get(path);
        if (s != null && soundId != -1) {
            s.setVolume(soundId, volume);
        }
    }

    public void stopAllInstances(String path) {
        Sound s = sounds.get(path);
        if (s != null) {
            Gdx.app.debug("AudioService", "[" + serviceId + "] Stopping all instances of: " + path);
            s.stop();
        }
    }

    public void stopInstance(String path, long soundId) {
        Sound s = sounds.get(path);
        if (s != null && soundId != -1) {
            Gdx.app.debug("AudioService", "[" + serviceId + "] Stopping instance ID " + soundId + " for path: " + path);
            s.stop(soundId);
        } else if (s == null) {
            Gdx.app.debug("AudioService", "[" + serviceId + "] Failed to stop instance ID " + soundId + ": path not found: " + path);
        } else {
            Gdx.app.debug("AudioService", "[" + serviceId + "] Failed to stop instance: invalid ID " + soundId + " for path: " + path);
        }
    }

    /**
     * Playback length in seconds, or {@link WavDuration#UNKNOWN} when it is not known — for a file that
     * has not been loaded yet, or one whose header could not be read (any non-WAV).
     * <p>
     * Callers must treat {@code UNKNOWN} as "cannot be limited" rather than as zero: zero would read as
     * "already finished" and turn a concurrency limit into no limit at all, silently.
     */
    public float getDuration(String path) {
        Float duration = path == null ? null : durations.get(path);
        return duration == null ? WavDuration.UNKNOWN : duration;
    }

    private Sound getOrLoadSound(String path) {
        Sound s = sounds.get(path);
        if (s == null) {
            loadSound(path);
            s = sounds.get(path);
        }
        return s;
    }

    public void dispose() {
        Gdx.app.debug("AudioService", "[" + serviceId + "] Disposing AudioService, clearing " + sounds.size() + " sounds");
        for (Map.Entry<String, Sound> entry : sounds.entrySet()) {
            entry.getValue().stop();
            entry.getValue().dispose();
        }
        sounds.clear();
        durations.clear();
    }
}
