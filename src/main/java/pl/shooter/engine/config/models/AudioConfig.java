package pl.shooter.engine.config.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Audio mix settings. Loaded from data/configs/audio.toml.
 * <p>
 * Not to be confused with {@link PlayerConfig.AudioConfig}, which holds the three volume sliders a
 * player owns — master, sfx, music. This one is the sound designer's side of the mix: how loud each
 * kind of sound is <b>relative to the others</b>, before any of the player's settings apply. A death
 * has to carry over a footstep whatever the master volume is set to, and that relationship is a
 * property of the game, not a preference.
 * <p>
 * The two layers multiply, along with {@code SoundDefinition.volume} for a single entity's
 * correction:
 *
 * <pre>
 * weight (here)  x  SoundDefinition.volume  x  sfxVolume  x  masterVolume
 * </pre>
 *
 * <p>
 * These numbers lived as literals inside {@code SoundSystem} until now. Every one of them was
 * arrived at by ear, several of them changed more than once, and each change cost a recompile — which
 * is a poor way to tune a mix, because judging two sounds against each other means hearing them
 * within seconds of one another.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AudioConfig {

    @JsonProperty("weights")
    public WeightsConfig weights = new WeightsConfig();

    /**
     * Loudness of each kind of sound relative to the others, in {@code [0, 1]}.
     * <p>
     * The defaults are exactly the values that were compiled in before this file existed, so a
     * missing or partial {@code audio.toml} sounds identical to the engine that had no such file.
     * {@code AudioConfigTest} holds them against the TOML and fails if the two drift apart.
     * <p>
     * A field here is only half the wiring: the key also has to be declared in
     * {@code ConfigValidator.getAudioSpec()}, because NightConfig's {@code correct()} discards
     * anything the spec does not know about. That is the failure mode this whole subsystem keeps
     * producing — configuration that reads as complete and does nothing — so the test checks all
     * three sides.
     */
    public static class WeightsConfig {

        /** A creature's death cry. Tied with {@link #taunt} and {@link #explosion} at the top. */
        @JsonProperty("death")
        public float death = 0.8f;

        /** The player's taunt after a kill streak. */
        @JsonProperty("taunt")
        public float taunt = 0.8f;

        /** A rocket or grenade going off — the loudest thing in the game, and rare enough to stay there. */
        @JsonProperty("explosion")
        public float explosion = 0.8f;

        /**
         * A creature's melee swing.
         * <p>
         * Above {@link #hit} despite an attack mattering less than being wounded, because the recording
         * itself is quieter: peak-normalised like the others, {@code melee.wav} still carries some 5 dB
         * less energy than {@code hit.wav}. Replacing the recording is the real fix; until then the
         * weight compensates.
         */
        @JsonProperty("melee")
        public float melee = 0.7f;

        /** Taking damage. */
        @JsonProperty("hit")
        public float hit = 0.6f;

        /** A creature's idle vocalisation between fights — the zombie moan. */
        @JsonProperty("idle")
        public float idle = 0.6f;

        /** Collecting an item. */
        @JsonProperty("pickup")
        public float pickup = 0.5f;

        /** Working the action to reload. */
        @JsonProperty("reload")
        public float reload = 0.5f;

        /** Firing a weapon that declares its own recording. */
        @JsonProperty("shoot")
        public float shoot = 0.4f;

        /**
         * Firing a weapon that declares nothing and falls back to {@code weapons/default/shoot.wav}.
         * <p>
         * Lower than {@link #shoot} — which is almost certainly historical rather than intended, since
         * the same event with the same meaning has no reason to be quieter for want of a declared path.
         * Kept as a separate key so moving these numbers out of Java changed no behaviour at all;
         * whether the two should simply be equal is a question for the next listening pass, and it is
         * only askable now that both are visible side by side.
         */
        @JsonProperty("shootDefault")
        public float shootDefault = 0.3f;

        /** Footsteps. */
        @JsonProperty("walk")
        public float walk = 0.4f;

        /** A held-down weapon loop — the flamethrower. */
        @JsonProperty("sustained")
        public float sustained = 0.4f;

        /** The dry-fire click of an empty weapon. */
        @JsonProperty("empty")
        public float empty = 0.3f;

        /**
         * A held weapon's own idle hum, from {@code WeaponComponent.idleSound}. Unrelated to
         * {@link #idle} despite the shared word: that one is the creature, this one is the machine it
         * carries, and the quietest thing the mix has.
         */
        @JsonProperty("weaponIdle")
        public float weaponIdle = 0.2f;
    }
}
