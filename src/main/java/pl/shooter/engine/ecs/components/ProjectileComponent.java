package pl.shooter.engine.ecs.components;

import pl.shooter.engine.ecs.Component;

/**
 * Component defining projectile behavior and impact strategy.
 *
 * <p><b>Behavior types:</b>
 * <ul>
 *   <li>{@link Behavior#STANDARD}  – ginie po trafieniu w ścianę lub encję.</li>
 *   <li>{@link Behavior#PIERCING}  – przechodzi przez encje, ginie na ścianie.</li>
 *   <li>{@link Behavior#BOUNCING}  – odbija się od ścian (axis-separated reflection)
 *       do {@link #maxBounces} razy, po czym ginie. Ginie też po trafieniu w encję.
 *       Obsługuje opcjonalny {@link #fuseTimer} (np. granat).</li>
 *   <li>{@link Behavior#EXPLODING} – [stub] ginie zadając obszarowe obrażenia.</li>
 *   <li>{@link Behavior#SPLITTING} – [stub] ginie spawniąc potomne pociski.</li>
 * </ul>
 */
public class ProjectileComponent implements Component {
    public float damage;
    public boolean piercing;
    public float lifetime;
    public float speed;
    public float knockbackForce = 200.0f;
    public int ownerId;
    public String weaponId;
    public boolean hasImpacted;
    public Behavior behavior = Behavior.STANDARD;
    public java.util.List<String> tags = new java.util.ArrayList<>();

    // --- Status Effects ---
    public String statusEffectType;
    public float statusEffectValue;
    public float statusEffectDuration;

    public enum Behavior {
        /** Ginie po trafieniu w ścianę lub encję. */
        STANDARD,
        /** Przechodzi przez encje, ginie na ścianie. */
        PIERCING,
        /** Odbija się od ścian (do maxBounces razy), ginie na encji lub po wyczerpaniu odbić. */
        BOUNCING,
        /** [stub] Ginie zadając obszarowe obrażenia przy trafieniu. */
        EXPLODING,
        /** [stub] Ginie spawniąc potomne pociski przy trafieniu. */
        SPLITTING
    }

    // --- Bouncing ---

    /** Maksymalna liczba odbić od ścian przed śmiercią pocisku. */
    public int maxBounces = 3;

    /** Licznik aktualnych odbić (runtime, nie serializowane w prefabie). */
    public int bounceCount = 0;

    /** Mnożnik prędkości stosowany po każdym odbiciu. Wartość < 1.0 oznacza utratę energii. */
    public float bounceDamping = 0.85f;

    // --- Fuse timer ---

    /**
     * Czas (w sekundach) do wymuszonego zniszczenia pocisku od momentu strzału.
     * Wartość &lt;= 0 oznacza brak zapalnika (pocisk ginie tylko przez kolizję).
     * Przydatne dla granatów: {@code BOUNCING} + {@code fuseTimer = 3.0}.
     */
    public float fuseTimer = -1f;
}
