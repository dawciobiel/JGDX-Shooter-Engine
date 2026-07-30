package pl.shooter.engine.ecs.systems;

import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.FloatArray;

import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.assets.AudioService;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.SoundComponent;
import pl.shooter.engine.ecs.components.SoundDefinition;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.events.BulletFiredEvent;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.DetonationEvent;
import pl.shooter.engine.events.EmptyWeaponEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.IdleSoundEvent;
import pl.shooter.engine.events.MeleeEvent;
import pl.shooter.engine.events.PickupEvent;
import pl.shooter.engine.events.ReloadEvent;
import pl.shooter.engine.events.SustainedSoundEvent;
import pl.shooter.engine.events.TauntEvent;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.events.HitEvent;

/**
 * Listens to game events and plays specific sounds.
 */
public class SoundSystem extends GameSystem {
    private record IdleSoundInstance(String path, long instanceId) {}
    
    private static final Logger logger = EngineLoggers.ECS;
    private final AudioService audioService;
    private final AssetService assetService;
    private final pl.shooter.engine.config.models.PlayerConfig playerConfig;

    /**
     * How loud each kind of sound is against the others, from data/configs/audio.toml.
     * <p>
     * These were literals in this class until the mix turned out to need several listening passes,
     * each of which cost a recompile. Judging a footstep against a death means hearing both within
     * seconds, so the numbers belong somewhere they can be changed between two runs of the game.
     */
    private final pl.shooter.engine.config.models.AudioConfig.WeightsConfig weights;

    private final Map<Integer, IdleSoundInstance> activeIdleSounds = new HashMap<>();
    private final Map<Integer, IdleSoundInstance> activeSustainedSounds = new HashMap<>();

    /**
     * Shared defaults for weapons that declare no sound of their own. The {@code weapons/default/}
     * subpath is part of the name because {@code resolveAudioPath} appends it whole to
     * {@code audio/sfx/global/} — a bare file name resolves to {@code null} and plays nothing.
     */
    private static final String DEFAULT_SHOOT = "weapons/default/shoot.wav";
    private static final String DEFAULT_RELOAD = "weapons/default/reload.wav";
    private static final String DEFAULT_EMPTY = "weapons/default/empty.wav";

    /** Clock for {@link SoundDefinition#minInterval}; every sound here arrives between updates. */
    private float totalTime = 0f;

    /**
     * How often self-scheduling sounds are checked. Deliberately far coarser than a frame: an idle
     * vocalisation is due every few seconds, so polling 60 times a second would allocate an entity
     * list per frame — which {@code EntityManager.getEntitiesWithComponents} does — to answer "not
     * yet" 59 times out of 60. The cost is that a wait is rounded up to the next tick, which at this
     * granularity cannot be heard.
     */
    private static final float IDLE_POLL_INTERVAL = 0.2f;

    private float idlePollTimer = 0f;

    /**
     * Identifies a concurrency budget: the same action played from the same recordings. Content
     * equality on the path list is what makes every entity built from one shared template draw on a
     * single budget — which is the whole point, since a per-entity limit is {@code minInterval}'s job.
     */
    private record LimitKey(SoundComponent.Action action, java.util.List<String> paths) {}

    /** When each currently audible instance of a limited action will finish. */
    private final Map<LimitKey, FloatArray> playingUntil = new HashMap<>();

    public SoundSystem(EntityManager entityManager, EventBus eventBus, AudioService audioService, AssetService assetService,
                       pl.shooter.engine.config.models.PlayerConfig playerConfig,
                       pl.shooter.engine.config.models.AudioConfig audioConfig) {
        super(entityManager);
        this.audioService = audioService;
        this.assetService = assetService;
        this.playerConfig = playerConfig;
        // Defaulted rather than required, so a caller that has no opinion on the mix — every test that
        // is not about volume — gets exactly the numbers that used to be compiled in here.
        this.weights = (audioConfig == null ? new pl.shooter.engine.config.models.AudioConfig() : audioConfig).weights;

        eventBus.subscribe(BulletFiredEvent.class, this::handleBulletFired);
        eventBus.subscribe(pl.shooter.engine.events.RaycastEvent.class, this::handleRaycast);
        eventBus.subscribe(HitEvent.class, this::handleHitSound);
        eventBus.subscribe(DeathEvent.class, this::handleDeathSound);
        eventBus.subscribe(EmptyWeaponEvent.class, this::handleEmptyClick);
        eventBus.subscribe(PickupEvent.class, this::handlePickupSound);
        eventBus.subscribe(ReloadEvent.class, this::handleReloadSound);
        eventBus.subscribe(IdleSoundEvent.class, this::handleIdleSound);
        eventBus.subscribe(TauntEvent.class, this::handleTaunt);
        eventBus.subscribe(MeleeEvent.class, this::handleMeleeSound);
        eventBus.subscribe(SustainedSoundEvent.class, this::handleSustainedSound);
        // Was missing entirely: handleDetonation existed, imported its event and was never
        // subscribed, so explosions have been silent for reasons no missing file explains.
        eventBus.subscribe(DetonationEvent.class, this::handleDetonation);
    }

    @Override
    public void update(float deltaTime) {
        // The clock lets event-driven sounds know how long it has been since this entity last made
        // this particular noise, and drives the self-scheduling ones below.
        totalTime += deltaTime;

        idlePollTimer += deltaTime;
        if (idlePollTimer < IDLE_POLL_INTERVAL) return;
        idlePollTimer = 0f;

        playScheduledSounds();
    }

    /**
     * Speed below which an entity counts as standing still, matching the threshold {@code AnimationSystem}
     * uses to leave the {@code MOVE} state — so footsteps and the walking animation agree on when walking
     * has stopped.
     */
    private static final float MOVING_SPEED_SQ = 0.01f;

    /**
     * Plays the sounds that schedule themselves. Unlike every other sound here there is no event to react
     * to — a creature moaning between fights, or its feet hitting the ground, is not triggered by anything
     * the engine publishes, so the system has to ask.
     */
    private void playScheduledSounds() {
        for (Entity entity : entityManager.getEntitiesWithComponents(SoundComponent.class)) {
            SoundComponent sc = entityManager.getComponent(entity, SoundComponent.class);
            if (sc == null) continue;

            // Neither a moan nor a footstep comes from a corpse. Checked before asking whether anything is
            // due, so a dead body does not keep drawing waits.
            HealthComponent health = entityManager.getComponent(entity, HealthComponent.class);
            if (health != null && health.isDead) continue;

            playIfDue(entity, sc, SoundComponent.Action.IDLE, weights.idle, 1f);

            // Footsteps run on the same mechanism as an idle moan, with two differences: they only happen
            // while the entity is actually moving, and their cadence follows how fast it is going.
            float rate = walkRate(entity);
            if (rate > 0f) {
                playIfDue(entity, sc, SoundComponent.Action.WALK, weights.walk, rate);
            }
        }
    }

    private void playIfDue(Entity entity, SoundComponent sc, SoundComponent.Action action,
                           float baseVolume, float rate) {
        SoundDefinition definition = sc.definition(action);
        if (definition == null) return;

        // Before isDue, so an entity blocked by a full scene does not lose its turn: it will be heard as
        // soon as a slot frees, rather than having to wait out a whole fresh interval.
        if (!hasConcurrencySlot(action, definition)) return;

        if (definition.isDue(totalTime, rate)) {
            play(entity, action, definition, baseVolume);
        }
    }

    /**
     * How fast this entity is moving relative to its own normal speed, or {@code 0} when it is not moving.
     * <p>
     * Relative rather than absolute, because a shambler at {@code baseSpeed} 100 and a runner at 220 should
     * both sound like they are walking normally when they are — the declared interval is the cadence at
     * normal speed for whatever creature declares it.
     */
    private float walkRate(Entity entity) {
        VelocityComponent velocity = entityManager.getComponent(entity, VelocityComponent.class);
        if (velocity == null) return 0f;

        float speedSq = velocity.vx * velocity.vx + velocity.vy * velocity.vy;
        if (speedSq <= MOVING_SPEED_SQ) return 0f;
        if (velocity.baseSpeed <= 0f) return 1f;

        return (float) Math.sqrt(speedSq) / velocity.baseSpeed;
    }

    /**
     * Whether another instance of this action may be heard right now, given {@link
     * SoundDefinition#maxConcurrent}.
     * <p>
     * Checked <b>before</b> the cadence gates on purpose. Those gates record state — {@code
     * shouldPlay} stamps the time, {@code isDue} draws the next wait — and letting them run for a play
     * that the scene limit then rejects would make {@code minInterval} measure from a sound nobody
     * heard, which is precisely the invariant the cadence work established.
     * <p>
     * Needs no duration itself: what is still playing is already known from the end times recorded
     * when those instances started.
     */
    private boolean hasConcurrencySlot(SoundComponent.Action action, SoundDefinition definition) {
        if (definition.maxConcurrent <= 0) return true;

        FloatArray active = playingUntil.get(new LimitKey(action, definition.paths));
        if (active == null) return true;

        dropFinished(active);
        if (active.size < definition.maxConcurrent) return true;

        logger.trace("[SoundSystem] {} skipped: {} of {} instances still playing",
                action, active.size, definition.maxConcurrent);
        return false;
    }

    /** Books the instance just started, so it counts against the budget until it finishes. */
    private void recordPlay(SoundComponent.Action action, SoundDefinition definition, String path) {
        if (definition.maxConcurrent <= 0) return;

        float duration = audioService.getDuration(path);
        if (duration <= 0f) {
            // Unknown length — anything but WAV. Booking it with a guessed end time would either
            // release the slot too early or hold it forever, so leave the action effectively unlimited
            // and say so once per play rather than pretending the limit works.
            //
            // Note for anyone tempted to delete this as redundant: it is not load-bearing, and no test
            // will stop you. Booking -1 gives an end time already in the past, which the next prune
            // discards, so the outcome is identical. What is lost is the log line explaining why the
            // limit is silently inactive, and an allocation for a budget that can never fill.
            logger.trace("[SoundSystem] {} cannot be limited, duration unknown for {}", action, path);
            return;
        }

        playingUntil.computeIfAbsent(new LimitKey(action, definition.paths), k -> new FloatArray(4))
                .add(totalTime + duration);
    }

    /** Compacts the end-time list in place, keeping only instances that are still audible. */
    private void dropFinished(FloatArray endTimes) {
        int kept = 0;
        for (int i = 0; i < endTimes.size; i++) {
            if (endTimes.get(i) > totalTime) {
                endTimes.set(kept++, endTimes.get(i));
            }
        }
        endTimes.truncate(kept);
    }

    /**
     * Plays an entity's own sound for the action, if it declares one and its cadence limits allow this
     * play through.
     *
     * @param baseVolume loudness of this action relative to the others, before the player's mixer
     *                   settings; comes from the weights in data/configs/audio.toml, which are tuned
     *                   by ear against each other
     */
    private void playAction(Entity entity, SoundComponent.Action action, float baseVolume) {
        if (entity == null) return;

        SoundComponent sc = entityManager.getComponent(entity, SoundComponent.class);
        SoundDefinition definition = sc == null ? null : sc.definition(action);
        if (definition == null) return;
        if (!hasConcurrencySlot(action, definition)) return;

        if (!definition.shouldPlay(totalTime)) {
            // Traced because chance and minInterval are tuned by ear: without this, a value set too
            // aggressively is indistinguishable from a sound that was never wired up.
            logger.trace("[SoundSystem] {} suppressed for entity {} (chance {}, minInterval {})",
                    action, entity.getId(), definition.chance, definition.minInterval);
            return;
        }

        play(entity, action, definition, baseVolume);
    }

    /**
     * Plays the action, past whatever decided it should happen. Split from {@link #playAction} because
     * self-scheduling sounds reach this point through {@link SoundDefinition#isDue(float)} instead of
     * {@link SoundDefinition#shouldPlay(float)}, and must not pass through both gates.
     */
    private void play(Entity entity, SoundComponent.Action action, SoundDefinition definition, float baseVolume) {
        String resolved = definition.pick();
        if (resolved == null) return;
        if (!Gdx.files.internal(resolved).exists()) {
            // Paths are literal here, so a typo cannot be caught by a resolver returning null.
            logger.warn("[SoundSystem] {} sound declared but missing: {}", action, resolved);
            return;
        }

        // Clamped because libGDX ignores anything above 1 without complaining, so an over-eager
        // volume in a config would quietly stop having an effect instead of erroring.
        float volume = Math.min(1f, baseVolume * definition.volume)
                * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
        float pitch = definition.rollPitch();
        logger.trace("[SoundSystem] {} played for entity {} at volume {} pitch {}: {}",
                action, entity.getId(), volume, pitch, resolved);
        audioService.playSound(resolved, volume, pitch);
        recordPlay(action, definition, resolved);
    }

    private void handleSustainedSound(SustainedSoundEvent event) {
        if (event.entity == null) return;
        int entityId = event.entity.getId();

        if (!event.shouldPlay) {
            activeSustainedSounds.remove(entityId);
            if (event.soundPath != null) {
                logger.trace("[SoundSystem] Force stopping ALL instances of sustained sound: {}", event.soundPath);
                audioService.stopAllInstances(event.soundPath);
            }
            return;
        }

        if (activeSustainedSounds.containsKey(entityId)) return;

        if (event.soundPath != null && Gdx.files.internal(event.soundPath).exists()) {
            float volume = weights.sustained * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
            long instanceId = audioService.playLoop(event.soundPath, volume);
            logger.trace("[SoundSystem] Started sustained sound instance {} for entity {} (path: {})", instanceId, entityId, event.soundPath);
            activeSustainedSounds.put(entityId, new IdleSoundInstance(event.soundPath, instanceId));
        }
    }


    private void handleIdleSound(IdleSoundEvent event) {
        if (event.entity == null) return;
        int entityId = event.entity.getId();
        
        // Handle stopping
        if (!event.shouldPlay) {
            IdleSoundInstance instance = activeIdleSounds.remove(entityId);
            if (instance != null) {
                audioService.stopInstance(instance.path(), instance.instanceId());
            }
            return;
        }

        // Handle starting
        if (activeIdleSounds.containsKey(entityId)) return;

        WeaponComponent weapon = entityManager.getComponent(event.entity, WeaponComponent.class);
        if (weapon != null && weapon.idleSound != null && Gdx.files.internal(weapon.idleSound).exists()) {
            float volume = weights.weaponIdle * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
            long instanceId = audioService.playLoop(weapon.idleSound, volume);
            activeIdleSounds.put(entityId, new IdleSoundInstance(weapon.idleSound, instanceId));
        }
    }

    private void handleTaunt(TauntEvent event) {
        // No global fallback on purpose: taunts are declared per entity as an explicit list of paths,
        // so the asset-consistency test can verify them. The directory scan this replaced was the last
        // audio path nothing could check — and it played for every entity, wanted or not.
        playAction(event.taunter, SoundComponent.Action.TAUNT, weights.taunt);
    }

    private void handleMeleeSound(MeleeEvent event) {
        // Sits above hit even though an attack matters less than being wounded — see the melee weight
        // in AudioConfig for why the recording needs the compensation.
        playAction(event.attacker, SoundComponent.Action.MELEE, weights.melee);
    }

    /**
     * A beam's sound, when it declares one. A {@code RaycastEvent} carrying no path is <b>silent</b>,
     * not a candidate for the shared default.
     * <p>
     * That distinction has to be made here, because this event carries no shooter — so
     * {@link #handleBulletFired} has no weapon to inspect and cannot tell "declares nothing, use the
     * default" apart from "deliberately silent". Two things were relying on the wrong answer. A weapon
     * holding a sustained loop had its beam sound suppressed at the source, only to have the global
     * default gunshot play over the loop instead. And chain lightning publishes one event per arc for the
     * visuals alone, each with no path — so every link in the chain fired a default gunshot, which is
     * how a single trigger pull on the lightning gun could produce a loop plus one shot per chained
     * target.
     */
    private void handleRaycast(pl.shooter.engine.events.RaycastEvent event) {
        if (event.soundPath == null) return;
        handleBulletFired(new BulletFiredEvent(null, event.soundPath, null));
    }

    private void handleBulletFired(BulletFiredEvent event) {
        WeaponComponent weapon = event.shooter == null
                ? null
                : entityManager.getComponent(event.shooter, WeaponComponent.class);

        if (weapon != null && weapon.isSustained) {
            return; // Sustained sounds are handled via SustainedSoundEvent
        }

        // The projectile speaks first. What a shot sounds like is a property of what leaves the barrel,
        // not of who pulled the trigger: two weapons chambered for the same round share one recording
        // without either declaring it, and that round fired by a zombie sounds like the round. Reading it
        // from the entity rather than a path is what gives a gunshot the whole declaration format —
        // variants, pitch variation, a scene-wide concurrency budget — none of which a single
        // WeaponComponent.shootSound string could express.
        if (event.projectile != null) {
            SoundComponent sc = entityManager.getComponent(event.projectile, SoundComponent.class);
            if (sc != null && sc.definition(SoundComponent.Action.SHOOT) != null) {
                playAction(event.projectile, SoundComponent.Action.SHOOT, weights.shoot);
                return;
            }
        }

        if (event.soundPath != null && !event.soundPath.equals("null")) {
            // Path should be already resolved by EntityFactory/CombatSystem
            if (Gdx.files.internal(event.soundPath).exists()) {
                float volume = weights.shoot * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
                audioService.playSound(event.soundPath, volume);
                return;
            }
        }

        // A weapon that consumes no ammunition has no muzzle, so it must not borrow a gunshot. Blades
        // were doing exactly that: they fire a projectile like any other weapon, declare no shootSound
        // of their own, and so fell through to the default — a machete swing sounded like a pistol.
        //
        // Checked here rather than above, so a blade that later declares its own sound still plays it.
        // Only the borrowed default is refused.
        if (weapon != null && !weapon.consumesAmmo) {
            logger.trace("[SoundSystem] no default shot sound for {}, which spends no ammunition", weapon.id);
            return;
        }

        // Fallback to the global shoot sound if any. See DEFAULT_SHOOT for why the subpath is part
        // of the name: a bare "shoot.wav" resolved to null and every weapon without its own
        // shootSound stayed silent.
        String fallback = assetService.resolveAudioPath(DEFAULT_SHOOT, "sfx", null);
        if (fallback != null) {
            float volume = weights.shootDefault * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
            audioService.playSound(fallback, volume);
        }
    }

    private void handleHitSound(HitEvent event) {
        playAction(event.victim, SoundComponent.Action.HIT, weights.hit);
    }

    private void handleDeathSound(DeathEvent event) {
        playAction(event.victim, SoundComponent.Action.DEATH, weights.death);
    }

    private void handleReloadSound(ReloadEvent event) {
        if (event.shooter == null) return;
        WeaponComponent weapon = entityManager.getComponent(event.shooter, WeaponComponent.class);
        playWeaponSound(weapon == null ? null : weapon.reloadSound, DEFAULT_RELOAD, weights.reload);
    }

    private void handleEmptyClick(EmptyWeaponEvent event) {
        // No guard for magazine-less weapons here any more. This handler briefly refused to click for
        // a weapon with magazineSize 0, because a blade sat permanently at magazineAmmo 0 and
        // CombatSystem routed every trigger pull into the empty-click branch. That was the audio layer
        // second-guessing combat; the branch itself is now gated on the weapon actually using
        // ammunition, so the event no longer arrives for a blade at all.
        WeaponComponent weapon = entityManager.getComponent(event.entity, WeaponComponent.class);
        playWeaponSound(weapon == null ? null : weapon.emptySound, DEFAULT_EMPTY, weights.empty);
    }

    /**
     * Plays a weapon's own recording, falling back to the shared default when it declares none.
     * <p>
     * These sounds belong to the <b>weapon</b>, not to whoever is holding it — a dry-fire click is a
     * property of the mechanism, so there is no per-entity variant to reach for. That is also why
     * {@code SoundComponent.Action} no longer lists {@code EMPTY_CLICK}.
     * <p>
     * Without the fallback, ten of the fifteen weapon prefabs were silent on both actions while
     * {@code reload.wav} and {@code empty.wav} sat in the default directory with no consumer
     * at all. The declared path is still preferred; the default only fills the gap.
     *
     * @param declared    the weapon's own path, already resolved, or {@code null}
     * @param defaultName name under {@code audio/sfx/global/}, including the {@code weapons/default/}
     *                    subpath — {@code resolveAudioPath} appends the whole thing, so a bare file
     *                    name resolves to {@code null} and plays nothing, which is the exact bug that
     *                    kept the default shot sound silent
     */
    private void playWeaponSound(String declared, String defaultName, float baseVolume) {
        float volume = baseVolume * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;

        if (declared != null && Gdx.files.internal(declared).exists()) {
            audioService.playSound(declared, volume);
            return;
        }

        String fallback = assetService.resolveAudioPath(defaultName, "sfx", null);
        if (fallback != null) {
            audioService.playSound(fallback, volume);
        }
    }

    private void handlePickupSound(PickupEvent event) {
        // Read from the item, not the picker: a medkit and an ammo box are different sounds, and the
        // picker is the same player either way. There is no global fallback — every PICKUP_* prefab and
        // every weapon declares its own, and SoundDeclarationFilesTest fails the build if one does not,
        // which is a louder failure than a shared sound quietly covering for a missing declaration.
        playAction(event.item, SoundComponent.Action.PICKUP, weights.pickup);
    }

    private void handleDetonation(DetonationEvent event) {
        String sound = assetService.resolveAudioPath("explosion.wav", "sfx", null);
        if (sound != null) {
            float volume = weights.explosion * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
            audioService.playSound(sound, volume);
        }
    }

    @Override public void dispose() {
        for (IdleSoundInstance instance : activeIdleSounds.values()) {
            audioService.stopInstance(instance.path(), instance.instanceId());
        }
        activeIdleSounds.clear();
        for (IdleSoundInstance instance : activeSustainedSounds.values()) {
            audioService.stopInstance(instance.path(), instance.instanceId());
        }
        activeSustainedSounds.clear();
        playingUntil.clear();
    }
}
