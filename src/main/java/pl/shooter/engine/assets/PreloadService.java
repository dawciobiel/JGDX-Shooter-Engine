package pl.shooter.engine.assets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import pl.shooter.engine.config.models.EntityPrefab;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.world.MapConfig;
import pl.shooter.engine.world.MapData;
import pl.shooter.engine.world.MapMetadata;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Service dedicated to preloading assets (atlases, textures, audio) recursively 
 * for a map and all its entities/prefabs before starting gameplay.
 */
public class PreloadService {

    public static void preloadMapAssets(MapData mapData, AssetService assetService, AudioService audioService, PrefabService prefabService) {
        if (mapData == null || assetService == null || audioService == null || prefabService == null) return;

        Set<String> visitedPrefabs = new HashSet<>();

        // 1. Preload fallback global sounds. Paths must match the ones SoundSystem asks for, or the
        // fallback decodes on first use instead of here — see resolveAudioPath, which appends the
        // name to audio/<category>/global/. Reload is the one that matters here: at 3.3 s it is by far
        // the longest of the three, so decoding it on first use would stutter mid-reload.
        String fallbackShoot = assetService.resolveAudioPath("weapons/default/shoot.wav", "sfx", null);
        if (fallbackShoot != null) audioService.loadSound(fallbackShoot);

        String fallbackReload = assetService.resolveAudioPath("weapons/default/reload.wav", "sfx", null);
        if (fallbackReload != null) audioService.loadSound(fallbackReload);

        String fallbackEmpty = assetService.resolveAudioPath("weapons/default/empty_weapon.wav", "sfx", null);
        if (fallbackEmpty != null) audioService.loadSound(fallbackEmpty);

        String fallbackPickup = assetService.resolveAudioPath("pickup.wav", "sfx", null);
        if (fallbackPickup != null) audioService.loadSound(fallbackPickup);

        // 2. Discover and preload global taunt sounds
        String resolvedDir = "assets/audio/sfx/global/taunt"; 
        try {
            FileHandle dir = Gdx.files.internal(resolvedDir);
            if (dir.exists() && dir.isDirectory()) {
                for (FileHandle file : dir.list()) {
                    if (file.extension().equalsIgnoreCase("wav") || file.extension().equalsIgnoreCase("mp3") || file.extension().equalsIgnoreCase("ogg")) {
                        audioService.loadSound(file.path());
                    }
                }
            }
        } catch (Exception e) {
            // Silently ignore if directory doesn't exist
        }

        // 3. Preload terrain sound loops
        String[] terrainLoops = {
            "water_loop.wav", "mud_loop.wav", "metal_loop.wav", "fire_loop.wav"
        };
        for (String loop : terrainLoops) {
            String resolved = assetService.resolvePath(loop, "audio/ambience");
            if (resolved != null) {
                audioService.loadSound(resolved);
            }
        }

        // 4. Preload Map Metadata audio/gameplay assets
        if (mapData.metadata != null) {
            MapMetadata.AudioSettings audioSettings = mapData.metadata.audio;
            if (audioSettings != null) {
                if (audioSettings.backgroundMusic != null) {
                    String resolved = assetService.resolvePath(audioSettings.backgroundMusic, "audio/music");
                    if (resolved != null) audioService.loadSound(resolved);
                }
                if (audioSettings.ambientSounds != null) {
                    for (String s : audioSettings.ambientSounds) {
                        String resolved = assetService.resolvePath(s, "audio/ambience");
                        if (resolved != null) audioService.loadSound(resolved);
                    }
                }
                if (audioSettings.soundscape != null) {
                    if (audioSettings.soundscape.loops != null) {
                        for (MapMetadata.AudioSettings.Soundscape.AmbientLoop loop : audioSettings.soundscape.loops) {
                            String resolved = assetService.resolvePath(loop.path, "audio/ambience");
                            if (resolved != null) audioService.loadSound(resolved);
                        }
                    }
                    if (audioSettings.soundscape.randomEvents != null) {
                        for (MapMetadata.AudioSettings.Soundscape.RandomAmbientEvent event : audioSettings.soundscape.randomEvents) {
                            String resolved = assetService.resolvePath(event.path, "audio/ambience");
                            if (resolved != null) audioService.loadSound(resolved);
                        }
                    }
                }
            }

            // The weather loop is driven by WeatherSystem, not by the soundscape above, so it needs
            // its own entry here — otherwise it decodes on the first playLoop, mid-gameplay.
            // Must resolve exactly like AmbientSoundSystem.setWeatherLoop does: AudioService keys
            // its cache by the resolved path, so a different form would preload a second entry.
            MapMetadata.RenderSettings render = mapData.metadata.render;
            if (render != null && render.weather != null && render.weather.audio != null) {
                String resolved = assetService.resolvePath(render.weather.audio.loop, "audio/ambience");
                if (resolved != null) audioService.loadSound(resolved);
            }

            MapMetadata.GameplaySettings gameplay = mapData.metadata.gameplay;
            if (gameplay != null) {
                if (gameplay.characterPrefab != null) {
                    preloadPrefab(gameplay.characterPrefab, "PLAYER", assetService, audioService, visitedPrefabs, prefabService);
                }
                if (gameplay.startingEquipment != null) {
                    if (gameplay.startingEquipment.weapons != null) {
                        for (String weapon : gameplay.startingEquipment.weapons) {
                            preloadPrefab(weapon, "WEAPON", assetService, audioService, visitedPrefabs, prefabService);
                        }
                    }
                    if (gameplay.startingEquipment.ammo != null) {
                        for (String ammoPrefab : gameplay.startingEquipment.ammo.keySet()) {
                            preloadPrefab(ammoPrefab, "AMMUNITION", assetService, audioService, visitedPrefabs, prefabService);
                        }
                    }
                }
            }
        }

        // 5. Preload level entities and spawner pools
        if (mapData.entities != null) {
            for (MapConfig.EntityEntry entry : mapData.entities) {
                String role = entry.role != null ? entry.role.toUpperCase() : "OBJECT";
                if (role.equals("PLAYER")) {
                    String characterPrefab = entry.prefabPath;
                    if (characterPrefab == null && mapData.metadata != null && mapData.metadata.gameplay != null) {
                        characterPrefab = mapData.metadata.gameplay.characterPrefab;
                    }
                    if (characterPrefab != null) {
                        preloadPrefab(characterPrefab, "PLAYER", assetService, audioService, visitedPrefabs, prefabService);
                    }
                } else if (role.equals("SPAWNER")) {
                    if (entry.properties.containsKey("enemyPool")) {
                        String pool = entry.properties.get("enemyPool").toString();
                        for (String p : pool.split(",")) {
                            preloadPrefab(p.trim(), "ENEMY", assetService, audioService, visitedPrefabs, prefabService);
                        }
                    } else if (entry.prefabPath != null) {
                        preloadPrefab(entry.prefabPath, "ENEMY", assetService, audioService, visitedPrefabs, prefabService);
                    }
                } else if (entry.prefabPath != null) {
                    preloadPrefab(entry.prefabPath, role, assetService, audioService, visitedPrefabs, prefabService);
                }
            }
        }
    }

    public static void preloadPrefab(String prefabPath, String role, AssetService assetService, AudioService audioService, Set<String> visitedPrefabs, PrefabService prefabService) {
        if (prefabPath == null || prefabPath.isEmpty()) return;
        if (!visitedPrefabs.add(prefabPath)) return; // Already visited/loaded

        try {
            EntityPrefab prefab = prefabService.getPrefab(prefabPath, role);
            if (prefab != null && prefab.components != null) {
                scanAndEnqueue(prefab.components, assetService, audioService, visitedPrefabs, prefabService);
            }
        } catch (Exception e) {
            System.err.println("[PreloadService] Failed to load/scan prefab: " + prefabPath + ". Error: " + e.getMessage());
        }
    }

    private static void scanAndEnqueue(Object obj, AssetService assetService, AudioService audioService, Set<String> visitedPrefabs, PrefabService prefabService) {
        if (obj == null) return;

        if (obj instanceof String value) {
            // Plain string value (e.g. in a List) — route by extension only
            enqueueByExtension(value.trim(), null, assetService, audioService, visitedPrefabs, prefabService);

        } else if (obj instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = entry.getKey() != null ? entry.getKey().toString() : "";
                Object val = entry.getValue();

                if (val instanceof String strVal) {
                    strVal = strVal.trim();
                    // Delegate to key-aware routing: resolveByConfigKey knows the category
                    enqueueByExtension(strVal, key, assetService, audioService, visitedPrefabs, prefabService);
                } else {
                    scanAndEnqueue(val, assetService, audioService, visitedPrefabs, prefabService);
                }
            }
        } else if (obj instanceof List) {
            for (Object val : (List<?>) obj) {
                scanAndEnqueue(val, assetService, audioService, visitedPrefabs, prefabService);
            }
        }
    }

    /**
     * Resolves and enqueues a single string value.
     *
     * @param value     raw value from the config (path or filename)
     * @param jsonKey   the JSON key under which this value was found, or null if unknown
     */
    private static void enqueueByExtension(String value, String jsonKey, AssetService assetService, AudioService audioService, Set<String> visitedPrefabs, PrefabService prefabService) {
        if (value == null || value.isEmpty()) return;

        if (value.endsWith(".json")) {
            preloadPrefab(value, null, assetService, audioService, visitedPrefabs, prefabService);

        } else if (value.endsWith(".atlas")) {
            // Atlas paths are already resolved by resolvePath inside loadAtlas()
            assetService.loadAtlas(value);

        } else if (value.endsWith(".png")) {
            // Use key-driven resolver so UI assets get the correct prefix
            String resolved = assetService.resolveByConfigKey(jsonKey, value);
            if (resolved != null) {
                assetService.loadTexture(resolved);
            }
            // If unresolvable, skip silently — file genuinely doesn't exist

        } else if (value.endsWith(".wav") || value.endsWith(".ogg") || value.endsWith(".mp3")) {
            // Use key-driven resolver so audio assets get the correct prefix
            String resolved = assetService.resolveByConfigKey(jsonKey, value);
            if (resolved != null) {
                audioService.loadSound(resolved);
            }
        }
    }
}

