package pl.shooter.engine.ecs.systems;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.MathUtils;

import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.assets.AudioService;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.SoundComponent;
import pl.shooter.engine.ecs.components.SoundDefinition;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.events.BulletFiredEvent;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.DetonationEvent;
import pl.shooter.engine.events.EmptyWeaponEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.IdleSoundEvent;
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
    private final List<String> tauntFiles = new ArrayList<>();
    private final Map<Integer, IdleSoundInstance> activeIdleSounds = new HashMap<>();
    private final Map<Integer, IdleSoundInstance> activeSustainedSounds = new HashMap<>();
    private boolean tauntsDiscovered = false;

    public SoundSystem(EntityManager entityManager, EventBus eventBus, AudioService audioService, AssetService assetService, pl.shooter.engine.config.models.PlayerConfig playerConfig) {
        super(entityManager);
        this.audioService = audioService;
        this.assetService = assetService;
        this.playerConfig = playerConfig;

        eventBus.subscribe(BulletFiredEvent.class, this::handleBulletFired);
        eventBus.subscribe(pl.shooter.engine.events.RaycastEvent.class, event -> handleBulletFired(new BulletFiredEvent(null, event.soundPath, null)));
        eventBus.subscribe(HitEvent.class, this::handleHitSound);
        eventBus.subscribe(DeathEvent.class, this::handleDeathSound);
        eventBus.subscribe(EmptyWeaponEvent.class, this::handleEmptyClick);
        eventBus.subscribe(PickupEvent.class, this::handlePickupSound);
        eventBus.subscribe(ReloadEvent.class, this::handleReloadSound);
        eventBus.subscribe(IdleSoundEvent.class, this::handleIdleSound);
        eventBus.subscribe(TauntEvent.class, this::handleTaunt);
        eventBus.subscribe(SustainedSoundEvent.class, this::handleSustainedSound);
    }

    @Override
    public void update(float deltaTime) {
        if (!tauntsDiscovered) {
            discoverTaunts();
            tauntsDiscovered = true;
        }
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
            float volume = 0.4f * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
            long instanceId = audioService.playLoop(event.soundPath, volume);
            logger.trace("[SoundSystem] Started sustained sound instance {} for entity {} (path: {})", instanceId, entityId, event.soundPath);
            activeSustainedSounds.put(entityId, new IdleSoundInstance(event.soundPath, instanceId));
        }
    }

    private void discoverTaunts() {
        // Taunts are in audio/sfx/global/taunt/
        String resolvedDir = "assets/audio/sfx/global/taunt"; 
        try {
            FileHandle dir = Gdx.files.internal(resolvedDir);
            if (dir.exists() && dir.isDirectory()) {
                tauntFiles.clear();
                for (FileHandle file : dir.list()) {
                    if (file.extension().equalsIgnoreCase("wav") || file.extension().equalsIgnoreCase("mp3")) {
                        tauntFiles.add(file.path());
                    }
                }
            }
        } catch (Exception e) {
            // Silently ignore if directory doesn't exist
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
            float volume = 0.2f * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
            long instanceId = audioService.playLoop(weapon.idleSound, volume);
            activeIdleSounds.put(entityId, new IdleSoundInstance(weapon.idleSound, instanceId));
        }
    }

    private void handleTaunt(TauntEvent event) {
        Entity taunter = event.taunter;
        if (taunter != null) {
            SoundComponent sc = entityManager.getComponent(taunter, SoundComponent.class);
            SoundDefinition definition = sc == null ? null : sc.definition(SoundComponent.Action.TAUNT);
            if (definition != null) {
                String resolved = definition.pick();
                if (resolved != null && Gdx.files.internal(resolved).exists()) {
                    float volume = 0.8f * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
                    audioService.playSound(resolved, volume, definition.rollPitch());
                    return;
                }
            }
        }

        // Fallback to global random taunt
        if (!tauntFiles.isEmpty()) {
            String randomTaunt = tauntFiles.get(MathUtils.random(tauntFiles.size() - 1));
            float volume = 0.8f * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
            audioService.playSound(randomTaunt, volume);
        }
    }

    private void handleBulletFired(BulletFiredEvent event) {
        if (event.shooter != null) {
            WeaponComponent weapon = entityManager.getComponent(event.shooter, WeaponComponent.class);
            if (weapon != null && weapon.isSustained) {
                return; // Sustained sounds are handled via SustainedSoundEvent
            }
        }

        if (event.soundPath != null && !event.soundPath.equals("null")) {
            // Path should be already resolved by EntityFactory/CombatSystem
            if (Gdx.files.internal(event.soundPath).exists()) {
                float volume = 0.4f * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
                audioService.playSound(event.soundPath, volume);
                return;
            }
        }
        
        // Fallback to global shoot sound if any. The path must include the weapons/default subpath:
        // resolveAudioPath appends fileName to audio/sfx/global/, and the file lives two levels
        // deeper, so a bare "shoot.wav" resolved to null and every weapon without its own
        // shootSound stayed silent.
        String fallback = assetService.resolveAudioPath("weapons/default/shoot.wav", "sfx", null);
        if (fallback != null) {
            float volume = 0.3f * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
            audioService.playSound(fallback, volume);
        }
    }

    private void handleHitSound(HitEvent event) {
        SoundComponent sc = entityManager.getComponent(event.victim, SoundComponent.class);
        SoundDefinition definition = sc == null ? null : sc.definition(SoundComponent.Action.HIT);
        if (definition != null) {
            String resolved = definition.pick();
            if (resolved != null && Gdx.files.internal(resolved).exists()) {
                float volume = 0.6f * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
                audioService.playSound(resolved, volume, definition.rollPitch());
            }
        }
    }

    private void handleDeathSound(DeathEvent event) {
        SoundComponent sc = entityManager.getComponent(event.victim, SoundComponent.class);
        SoundDefinition definition = sc == null ? null : sc.definition(SoundComponent.Action.DEATH);
        if (definition != null) {
            String resolved = definition.pick();
            if (resolved != null && Gdx.files.internal(resolved).exists()) {
                float volume = 0.8f * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
                audioService.playSound(resolved, volume, definition.rollPitch());
            }
        }
    }

    private void handleReloadSound(ReloadEvent event) {
        if (event.shooter == null) return;
        WeaponComponent weapon = entityManager.getComponent(event.shooter, WeaponComponent.class);
        if (weapon != null && weapon.reloadSound != null && Gdx.files.internal(weapon.reloadSound).exists()) {
            float volume = 0.5f * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
            audioService.playSound(weapon.reloadSound, volume);
        }
    }

    private void handleEmptyClick(EmptyWeaponEvent event) {
        WeaponComponent weapon = entityManager.getComponent(event.entity, WeaponComponent.class);
        if (weapon != null && weapon.emptySound != null && Gdx.files.internal(weapon.emptySound).exists()) {
            float volume = 0.3f * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
            audioService.playSound(weapon.emptySound, volume);
        }
    }

    private void handlePickupSound(PickupEvent event) {
        String sound = assetService.resolveAudioPath("pickup.wav", "sfx", null);
        if (sound != null) {
            float volume = 0.5f * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
            audioService.playSound(sound, volume);
        }
    }

    private void handleDetonation(DetonationEvent event) {
        String sound = assetService.resolveAudioPath("explosion.wav", "sfx", null);
        if (sound != null) {
            float volume = 0.8f * playerConfig.audio.sfxVolume * playerConfig.audio.masterVolume;
            audioService.playSound(sound, volume);
        }
    }

    @Override public void dispose() {
        tauntFiles.clear();
        for (IdleSoundInstance instance : activeIdleSounds.values()) {
            audioService.stopInstance(instance.path(), instance.instanceId());
        }
        activeIdleSounds.clear();
        for (IdleSoundInstance instance : activeSustainedSounds.values()) {
            audioService.stopInstance(instance.path(), instance.instanceId());
        }
        activeSustainedSounds.clear();
    }
}
