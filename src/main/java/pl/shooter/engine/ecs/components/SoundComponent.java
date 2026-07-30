package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Sounds an entity makes, one {@link SoundDefinition} per action.
 * <p>
 * All of these are read by {@code SoundSystem}. {@code SHOOT} is declared on the <b>projectile</b>
 * prefab rather than on whoever fires it: what a shot sounds like is a property of what leaves the
 * barrel, so two weapons chambered for the same round share one recording without either declaring it.
 * A weapon that fires no projectile — a raycast or a lightning arc — still carries its own
 * {@code WeaponComponent.shootSound}, which also remains the fallback for anything not migrated. {@code EMPTY_CLICK} used to sit here and was removed: a dry-fire
 * click is a property of the mechanism, so it belongs to {@code WeaponComponent.emptySound}, and there
 * is no sensible per-entity variant of it. Firearms carry their own paths on {@code WeaponComponent}
 * ({@code shootSound}, {@code reloadSound}, {@code emptySound}), which is why {@code MELEE} is its own
 * action rather than an overload of {@code SHOOT}: an unarmed attack belongs to the creature, not to a
 * weapon it does not have.
 * <p>
 * The declaration format deliberately has <b>no backward compatibility</b> with the earlier
 * {@code soundPaths: { ACTION: "file.wav" }} shape: the engine is still being built, so the config
 * files were rewritten instead of teaching the code to accept both. Details and the target format
 * with probability and concurrency limits: docs/system-dzwieku.md.
 */
public class SoundComponent implements Component {
    public enum Action {
        SHOOT,
        HIT,
        DEATH,
        WALK,
        PICKUP, // New action for collecting items
        TAUNT,
        MELEE,
        /**
         * The creature's own idle vocalisation — a zombie's moan between fights. Distinct from
         * {@code WeaponComponent.idleSound}, which is a held weapon's hum and travels by
         * {@code IdleSoundEvent}; the two are unrelated despite the shared word. This one has no
         * event: it schedules itself through {@code SoundDefinition.maxInterval}.
         */
        IDLE
    }

    public Map<Action, SoundDefinition> actions = new HashMap<>();

    public SoundComponent() {}

    /** Convenience for tests and code-built entities; configuration goes through Jackson. */
    public void addSound(Action action, String... paths) {
        actions.put(action, new SoundDefinition(paths));
    }

    /** Declaration for the action, or {@code null} when the entity does not declare it. */
    public SoundDefinition definition(Action action) {
        return actions.get(action);
    }

    /**
     * Path to play for the given action, or {@code null} when the action is not declared. Repeated
     * calls rotate through the declared variants without repeating one back to back.
     * <p>
     * Callers that also want the pitch should take the {@link #definition(Action)} instead, so both
     * values come from the same object rather than two lookups.
     */
    public String pick(Action action) {
        SoundDefinition definition = actions.get(action);
        return definition == null ? null : definition.pick();
    }
}
