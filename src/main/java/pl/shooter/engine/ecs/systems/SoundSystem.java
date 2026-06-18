package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.MathUtils;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.assets.AudioService;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.SoundComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.events.*;
import pl.shooter.events.HitEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import pl.shooter.engine.logging.EngineLoggers;

/**
 * Listens to game events and plays specific sounds.
 */
public class SoundSystem extends GameSystem {
    private record IdleSoundInstance(String path, long instanceId) {}
    
    private static final Logger logger = EngineLoggers.ECS;
    private final AudioService audioService;
    private final AssetService assetService;
    private final List<String> tauntFiles = new ArrayList<>();
    private final Map<Integer, IdleSoundInstance> activeIdleSounds = new HashMap<>();
    private final Map<Integer, IdleSoundInstance> activeSustainedSounds = new HashMap<>();
    private boolean tauntsDiscovered = false;

    public SoundSystem(EntityManager entityManager, EventBus eventBus, AudioService audioService, AssetService assetService) {
        super(entityManager);
        this.audioService = audioService;
        this.assetService = assetService;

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
            long instanceId = audioService.playLoop(event.soundPath, 0.4f);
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
                        audioService.loadSound(file.path());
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
            long instanceId = audioService.playLoop(weapon.idleSound, 0.2f);
            activeIdleSounds.put(entityId, new IdleSoundInstance(weapon.idleSound, instanceId));
        }
    }

    private void handleTaunt(TauntEvent event) {
        Entity taunter = event.taunter;
        if (taunter != null) {
            SoundComponent sc = entityManager.getComponent(taunter, SoundComponent.class);
            if (sc != null && sc.soundPaths.containsKey(SoundComponent.Action.TAUNT)) {
                String resolved = sc.soundPaths.get(SoundComponent.Action.TAUNT);
                if (resolved != null && Gdx.files.internal(resolved).exists()) {
                    audioService.playSound(resolved, 0.8f);
                    return;
                }
            }
        }

        // Fallback to global random taunt
        if (!tauntFiles.isEmpty()) {
            String randomTaunt = tauntFiles.get(MathUtils.random(tauntFiles.size() - 1));
            audioService.playSound(randomTaunt, 0.8f);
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
                audioService.playSound(event.soundPath, 0.4f);
                return;
            }
        }
        
        // Fallback to global shoot sound if any
        String fallback = assetService.resolveAudioPath("shoot.wav", "sfx", null);
        if (fallback != null) audioService.playSound(fallback, 0.3f);
    }

    private void handleHitSound(HitEvent event) {
        SoundComponent sc = entityManager.getComponent(event.victim, SoundComponent.class);
        if (sc != null && sc.soundPaths.containsKey(SoundComponent.Action.HIT)) {
            String resolved = sc.soundPaths.get(SoundComponent.Action.HIT);
            if (resolved != null && Gdx.files.internal(resolved).exists()) {
                audioService.playSound(resolved, 0.6f);
            }
        }
    }

    private void handleDeathSound(DeathEvent event) {
        SoundComponent sc = entityManager.getComponent(event.victim, SoundComponent.class);
        if (sc != null && sc.soundPaths.containsKey(SoundComponent.Action.DEATH)) {
            String resolved = sc.soundPaths.get(SoundComponent.Action.DEATH);
            if (resolved != null && Gdx.files.internal(resolved).exists()) {
                audioService.playSound(resolved, 0.8f);
            }
        }
    }

    private void handleReloadSound(ReloadEvent event) {
        if (event.shooter == null) return;
        WeaponComponent weapon = entityManager.getComponent(event.shooter, WeaponComponent.class);
        if (weapon != null && weapon.reloadSound != null && Gdx.files.internal(weapon.reloadSound).exists()) {
            audioService.playSound(weapon.reloadSound, 0.5f);
        }
    }

    private void handleEmptyClick(EmptyWeaponEvent event) {
        WeaponComponent weapon = entityManager.getComponent(event.entity, WeaponComponent.class);
        if (weapon != null && weapon.emptySound != null && Gdx.files.internal(weapon.emptySound).exists()) {
            audioService.playSound(weapon.emptySound, 0.3f);
        }
    }

    private void handlePickupSound(PickupEvent event) {
        String sound = assetService.resolveAudioPath("pickup.wav", "sfx", null);
        if (sound != null) audioService.playSound(sound, 0.5f);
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
