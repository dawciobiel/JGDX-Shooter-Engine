package pl.shooter.engine.ecs.systems;

import org.slf4j.Logger;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.fasterxml.jackson.databind.ObjectMapper;

import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.JsonService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.RenderingConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.AnimationComponent;
import pl.shooter.engine.ecs.components.ColliderComponent;
import pl.shooter.engine.ecs.components.DamageRequest;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.IntentComponent;
import pl.shooter.engine.ecs.components.InventoryComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.ecs.components.WeaponMountComponent;
import pl.shooter.engine.ecs.components.ai.MeleeTraitComponent;
import pl.shooter.engine.events.BulletFiredEvent;
import pl.shooter.engine.events.EmptyWeaponEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.MeleeEvent;
import pl.shooter.engine.events.ReloadEvent;
import pl.shooter.engine.events.ShootEvent;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.world.GameMap;

/**
 * Handles the logic of combat, weapon firing, reloading, and projectile spawning.
 */
public class CombatSystem extends GameSystem {
    private static final Logger logger = EngineLoggers.COMBAT;
    private final EventBus eventBus;
    private final EntityFactory entityFactory;
    private final ConfigService configService;
    private final PrefabService prefabService;
    private final ObjectMapper mapper;
    private final GameMap map;
    private final RenderingConfig renderingConfig;
    private float totalTime = 0;

    // Scratch objects reused across shots to avoid per-shot allocations in the combat hot path.
    // Safe because handleShoot dispatches one non-reentrant shot per ShootEvent (single-threaded update()).
    private final Vector2 muzzleScratch = new Vector2();
    private final Vector2 hitPointScratch = new Vector2();
    private final java.util.Set<Entity> lightningHitScratch = new java.util.HashSet<>();

    public CombatSystem(EntityManager entityManager, EventBus eventBus, EntityFactory entityFactory,
            ConfigService configService, PrefabService prefabService, GameMap map, RenderingConfig renderingConfig) {
        super(entityManager);
        this.eventBus = eventBus;
        this.entityFactory = entityFactory;
        this.configService = configService;
        this.prefabService = prefabService;
        this.mapper = JsonService.getMapper();
        this.map = map;
        this.renderingConfig = renderingConfig;
        eventBus.subscribe(ShootEvent.class, this::handleShoot);
        // ManualReloadRequest is no longer used, we use IntentComponent
    }

    @Override
    public void update(float deltaTime) {
        totalTime += deltaTime;
        for (Entity entity : entityManager.getEntitiesWithComponents(IntentComponent.class)) {
            HealthComponent health = entityManager.getComponent(entity, HealthComponent.class);
            if (health != null && health.isDead) continue;

            IntentComponent ic = entityManager.getComponent(entity, IntentComponent.class);
            WeaponComponent weapon = entityManager.getComponent(entity, WeaponComponent.class);
            InventoryComponent inv = entityManager.getComponent(entity, InventoryComponent.class);
            MeleeTraitComponent melee = entityManager.getComponent(entity, MeleeTraitComponent.class);

            // 1. Update weapon state (reload timer) if exists
            if (weapon != null && weapon.isReloading) {
                weapon.reloadTimer += deltaTime;
                if (weapon.reloadTimer >= weapon.reloadTime) {
                    finishReload(weapon, inv);
                }
            }

            // 2. Process Intentions
            // Handle Reload Intent (Weapon only)
            if (ic.wantsToReload && weapon != null && !weapon.isReloading && inv != null) {
                startReload(entity, weapon, inv);
            }

            // Handle Shooting Intent (Weapon only)
            if (ic.wantsToShoot && weapon != null) {
                // A weapon that consumes nothing is never held back by an empty magazine. Without this
                // the knife and the machete could not attack at all: with no magazineSize declared,
                // magazineAmmo sat at 0 and this condition never held, so every trigger pull fell
                // through to the empty-click branch below instead of attacking.
                boolean hasShot = !weapon.consumesAmmo || weapon.magazineAmmo > 0;
                if (!weapon.isReloading && hasShot && (totalTime - weapon.lastShotTime) >= weapon.fireRate) {
                    weapon.triggerShoot(totalTime);
                    // The one publish that starts a shot. BulletFiredEvent is NOT published here: the
                    // ShootEvent above reaches handleShoot synchronously on this same bus, and each fire
                    // path publishes its own — fireProjectile with the projectile it just created, the
                    // raycast paths through RaycastEvent. Publishing here as well is what made every
                    // gunshot play twice per trigger pull, one frame apart, for as long as this method
                    // has existed.
                    eventBus.publish(new ShootEvent(entity, ic.targetX, ic.targetY, weapon.id));

                    // Sustained sound start
                    if (weapon.isSustained && !weapon.isSustainedSoundPlaying) {
                        weapon.isSustainedSoundPlaying = true;
                        logger.trace("Entity {} STARTING sustained sound: {}", entity.getId(), weapon.shootSound);
                        eventBus.publish(new pl.shooter.engine.events.SustainedSoundEvent(entity, weapon.shootSound, true));
                    }
                    weapon.lastUpdateFrameTime = totalTime;
                // The consumesAmmo test here is defensive, not load-bearing: with consumesAmmo false the
                // branch above is always eligible, so this one is unreachable for a blade — verified by
                // removing it and watching the suite stay green. It is kept because the reachability
                // argument depends on three conditions lining up, and a weapon that stops consuming
                // ammunition should not report an empty magazine under any of them.
                } else if (weapon.consumesAmmo && weapon.magazineAmmo <= 0 && !weapon.isReloading
                        && (totalTime - weapon.lastShotTime) >= weapon.fireRate) {
                    // Debounced Empty Click
                    float minDelay = configService.getEngineConfig().combat.minEmptyClickDelay;
                    if ((totalTime - weapon.lastShotTime) >= Math.max(weapon.fireRate, minDelay)) {
                        weapon.lastShotTime = totalTime;
                        eventBus.publish(new EmptyWeaponEvent(entity));
                        if (weapon.autoReload && inv != null) {
                            startReload(entity, weapon, inv);
                        }
                    }
                }
                // Move reset after sustained sound check or use a local flag
            } else if (weapon != null && !weapon.isReloading && !ic.wantsToShoot) {
                // Trigger Idle Sound Event if idle
                if (weapon.idleSound != null) {
                    eventBus.publish(new pl.shooter.engine.events.IdleSoundEvent(entity, true));
                }
            } else if (weapon != null && (weapon.isReloading || ic.wantsToShoot)) {
                eventBus.publish(new pl.shooter.engine.events.IdleSoundEvent(entity, false));
            }

            // Sustained sound stop check: if weapon is sustained and we haven't fired this frame
            if (weapon != null && weapon.isSustained && weapon.isSustainedSoundPlaying) {
                // Stop if: not wanting to shoot, or reloading, or out of ammo, or simply too much time passed
                if (!ic.wantsToShoot || weapon.isReloading || weapon.magazineAmmo <= 0 || (totalTime - weapon.lastUpdateFrameTime > weapon.fireRate * 2.0f)) {
                    weapon.isSustainedSoundPlaying = false;
                    logger.trace("Entity {} STOPPING sustained sound. WantsShoot={}, Reloading={}, Ammo={}, TimeDelta={}", 
                        entity.getId(), ic.wantsToShoot, weapon.isReloading, weapon.magazineAmmo, (totalTime - weapon.lastUpdateFrameTime));
                    eventBus.publish(new pl.shooter.engine.events.SustainedSoundEvent(entity, weapon.shootSound, false));
                }
            }

            // Reset shoot intent at the very end of the loop
            ic.wantsToShoot = false;
            
            // Handle Melee Intent
            if (ic.wantsToMelee && melee != null) {
                handleMeleeAttack(entity);
            }
        }
    }

    private void startReload(Entity shooter, WeaponComponent weapon, InventoryComponent inv) {
        if (weapon.isReloading) return;
        
        int reserve = (weapon.ammoId != null) ? inv.getAmmoCount(weapon.ammoId) : 0;
        if (reserve > 0 && weapon.magazineAmmo < weapon.magazineSize) {
            weapon.isReloading = true;
            weapon.reloadTimer = 0;
            eventBus.publish(new ReloadEvent(shooter));
            logger.debug("Entity {} started reloading weapon {}", shooter.getId(), weapon.id);
        }
    }

    private void finishReload(WeaponComponent weapon, InventoryComponent inv) {
        weapon.isReloading = false;
        weapon.reloadTimer = 0;
        
        if (weapon.ammoId == null) return;
        
        int available = inv.getAmmoCount(weapon.ammoId);
        int needed = weapon.magazineSize - weapon.magazineAmmo;
        int take = Math.min(available, needed);
        
        inv.addAmmo(weapon.ammoId, -take);
        weapon.magazineAmmo += take;
        logger.debug("Weapon {} reload finished. Mag: {}", weapon.id, weapon.magazineAmmo);
    }

    private void handleMeleeAttack(Entity attacker) {
        MeleeTraitComponent melee = entityManager.getComponent(attacker, MeleeTraitComponent.class);
        if (melee == null || (totalTime - melee.lastAttackTime) < melee.cooldown)
            return;

        melee.lastAttackTime = totalTime;
        // Announced here, on the swing, rather than where damage is applied below: a miss still makes
        // a noise, and a swing that reaches two victims is one attack, not two.
        eventBus.publish(new MeleeEvent(attacker));

        AnimationComponent anim = entityManager.getComponent(attacker, AnimationComponent.class);
        if (anim != null) {
            anim.currentState = AnimationComponent.State.MELEE;
            anim.stateTime = 0;
        }

        TransformComponent tAttacker = entityManager.getComponent(attacker, TransformComponent.class);
        if (tAttacker != null) {
            float range = melee.range;
            boolean attackerIsPlayer = entityManager.hasComponent(attacker, PlayerComponent.class);

            for (Entity candidate : entityManager.getEntitiesWithComponents(HealthComponent.class, TransformComponent.class)) {
                if (candidate.equals(attacker)) continue;
                
                boolean victimIsAI = entityManager.hasComponent(candidate, AIComponent.class);
                boolean victimIsPlayer = entityManager.hasComponent(candidate, PlayerComponent.class);

                // Only hit if they are on opposing teams
                if ((attackerIsPlayer && victimIsAI) || (!attackerIsPlayer && victimIsPlayer)) {
                    TransformComponent tCand = entityManager.getComponent(candidate, TransformComponent.class);
                    float dist = Vector2.dst(tAttacker.x, tAttacker.y, tCand.x, tCand.y);
                    if (dist <= range) {
                        entityManager.addComponent(candidate, new DamageRequest(attacker.getId(), (int)melee.damage, 0, 0, "melee"));
                    }
                }
            }
        }
    }

    private void handleShoot(ShootEvent event) {
        Entity shooter = event.shooter;
        WeaponComponent weapon = entityManager.getComponent(shooter, WeaponComponent.class);
        InventoryComponent inv = entityManager.getComponent(shooter, InventoryComponent.class);
        
        if (weapon == null) return;

        switch (weapon.attackType) {
            case PROJECTILE -> fireProjectile(shooter, event, weapon, inv);
            case RAYCAST -> fireRaycast(shooter, event, weapon, inv);
            case LIGHTNING -> fireLightning(shooter, event, weapon, inv);
            // CONTINUOUS has no dedicated fire path on purpose. It is a reserved AttackType
            // slot for a never-built continuous-beam weapon: introduced with the AttackType
            // strategy pattern in 7059fb1, its fireContinuous() body was ALWAYS an empty stub
            // ("// Implementation for CONTINUOUS (e.g. Beam)"), so CONTINUOUS never had any
            // behaviour. The empty stub method was deleted in 8df908b6, leaving this no-op
            // case; the enum value is kept as a placeholder. Sustained fire that actually
            // exists uses an ordinary fire path plus the isSustained flag for looping audio:
            // the flamethrower on PROJECTILE, the lightning gun on LIGHTNING. This comment
            // asserted the flamethrower did so long before it was true — the prefab carried
            // no isSustained at all, so it fired one-shots at its 0.05 s fire rate instead.
            // No weapon prefab declares CONTINUOUS. See docs/known-issues.md.
            case CONTINUOUS -> {}
        }
    }

    private void fireLightning(Entity shooter, ShootEvent event, WeaponComponent weapon, InventoryComponent inv) {
        TransformComponent shooterTransform = entityManager.getComponent(shooter, TransformComponent.class);
        if (shooterTransform == null) return;

        Vector2 muzzlePos = getMuzzleWorldPos(shooter, weapon);
        Vector2 hitPoint = hitPointScratch;
        Entity hitEntity = performRaycast(muzzlePos.x, muzzlePos.y, event.targetX, event.targetY, shooter, weapon.maxRange, hitPoint);
        float visualEndX = hitPoint.x;
        float visualEndY = hitPoint.y;

        java.util.Set<Entity> alreadyHit = lightningHitScratch;
        alreadyHit.clear();
        alreadyHit.add(shooter);

        // Primary Target
        if (hitEntity != null) {
            applyLightningEffect(shooter, hitEntity, weapon);
            alreadyHit.add(hitEntity);

            // Chain Targets
            Entity currentTarget = hitEntity;
            for (int i = 0; i < weapon.maxChainTargets; i++) {
                Entity nextTarget = findNearestValidTarget(currentTarget, shooter, weapon.chainRadius, alreadyHit);
                if (nextTarget == null) break;

                applyLightningEffect(shooter, nextTarget, weapon);
                alreadyHit.add(nextTarget);
                
                // Visual feedback for chain
                TransformComponent t1 = entityManager.getComponent(currentTarget, TransformComponent.class);
                TransformComponent t2 = entityManager.getComponent(nextTarget, TransformComponent.class);
                eventBus.publish(new pl.shooter.engine.events.RaycastEvent(t1.x, t1.y, t2.x, t2.y, null, "#00FFFF", weapon.beamWidth, pl.shooter.engine.events.RaycastEvent.Type.LIGHTNING));
                
                currentTarget = nextTarget;
            }
        }

        if (entityManager.hasComponent(shooter, PlayerComponent.class)) {
            eventBus.publish(new pl.shooter.engine.events.CameraShakeEvent(weapon.shakeIntensity, weapon.shakeDuration));
        }

        String color = weapon.fireModes.getOrDefault("laserColor", "#00FFFF");
        eventBus.publish(new pl.shooter.engine.events.RaycastEvent(muzzlePos.x, muzzlePos.y, visualEndX, visualEndY, shotSoundFor(weapon), color, weapon.beamWidth, pl.shooter.engine.events.RaycastEvent.Type.LIGHTNING));
    }

    /**
     * The path a beam weapon's {@code RaycastEvent} should carry: its {@code shootSound}, or nothing at
     * all when the weapon holds a sustained loop.
     * <p>
     * A sustained weapon must not also produce a per-shot sound, and {@code SoundSystem} cannot decide
     * that on its own here: it reaches this path through a {@code RaycastEvent}, which carries no
     * shooter, so its {@code isSustained} guard has nothing to inspect. The lightning gun fired both for
     * exactly that reason — the loop from {@code SustainedSoundEvent} and a one-shot from the beam, layered
     * on top of each other every time the trigger was held.
     */
    private String shotSoundFor(WeaponComponent weapon) {
        return weapon.isSustained ? null : weapon.shootSound;
    }

    private void applyLightningEffect(Entity shooter, Entity target, WeaponComponent weapon) {
        float damage = weapon.fireModes.get("damage") != null ? Float.parseFloat(weapon.fireModes.get("damage")) : 10f;
        entityManager.addComponent(target, new DamageRequest(shooter.getId(), (int)damage, 0, 0, weapon.id));
        // TODO: Implement actual Slow Component/Effect here later
    }

    private Entity findNearestValidTarget(Entity source, Entity originalShooter, float radius, java.util.Set<Entity> alreadyHit) {
        TransformComponent sourceT = entityManager.getComponent(source, TransformComponent.class);
        if (sourceT == null) return null;
        
        boolean shooterIsPlayer = entityManager.hasComponent(originalShooter, PlayerComponent.class);
        Entity nearest = null;
        float minDst = radius;
        
        for (Entity entity : entityManager.getEntitiesWithComponents(TransformComponent.class, HealthComponent.class)) {
            if (alreadyHit.contains(entity)) continue;
            
            // Team check
            boolean isEnemy = entityManager.hasComponent(entity, AIComponent.class);
            boolean isPlayer = entityManager.hasComponent(entity, PlayerComponent.class);
            if (!((shooterIsPlayer && isEnemy) || (!shooterIsPlayer && isPlayer))) continue;

            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
            float dst = Vector2.dst(sourceT.x, sourceT.y, t.x, t.y);
            if (dst < minDst) {
                if (isPathClear(sourceT.x, sourceT.y, t.x, t.y)) {
                    minDst = dst;
                    nearest = entity;
                }
            }
        }
        return nearest;
    }

    private boolean isPathClear(float x1, float y1, float x2, float y2) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        int steps = (int)(dist / 4f);
        if (steps < 1) steps = 1;
        
        for (int i = 1; i <= steps; i++) {
            float tx = x1 + (x2 - x1) * i / steps;
            float ty = y1 + (y2 - y1) * i / steps;
            if (map != null && !map.isWalkable(tx, ty)) return false;
        }
        return true;
    }



    private void fireProjectile(Entity shooter, ShootEvent event, WeaponComponent weapon, InventoryComponent inv) {
        AnimationComponent anim = entityManager.getComponent(shooter, AnimationComponent.class);
        if (anim != null) {
            anim.currentState = AnimationComponent.State.SHOOT;
            anim.stateTime = 0;
        }

        String projPath = weapon.fireModes.get("primary");
        TransformComponent shooterTransform = entityManager.getComponent(shooter, TransformComponent.class);
        
        Vector2 muzzlePos = getMuzzleWorldPos(shooter, weapon);
        float baseAngle = MathUtils.atan2(event.targetY - muzzlePos.y, event.targetX - muzzlePos.x) * MathUtils.radiansToDegrees;
        
        float muzzleX = (weapon.muzzleOffset != null) ? weapon.muzzleOffset.getOrDefault("x", 0f) : 0f;
        float muzzleY = (weapon.muzzleOffset != null) ? weapon.muzzleOffset.getOrDefault("y", 0f) : 0f;
        
        float finalAngle = baseAngle + MathUtils.random(-weapon.spread, weapon.spread);

        boolean isPlayer = entityManager.hasComponent(shooter, PlayerComponent.class);
        int category = isPlayer ? pl.shooter.engine.ecs.CollisionLayers.PLAYER_PROJ : pl.shooter.engine.ecs.CollisionLayers.ENEMY_PROJ;

        Entity projectile = entityFactory.createProjectile(projPath, shooter, muzzlePos.x, muzzlePos.y, finalAngle, category);
        entityFactory.createMuzzleFlash(shooter, muzzleX, muzzleY);

        // After creation, not before, because the projectile is what the shot now sounds like: a rifle
        // round and a rocket differ by what leaves the barrel, not by who pulled the trigger. Two
        // weapons firing the same round therefore share one recording without either declaring it, and
        // the same round fired by a zombie sounds like the round. The weapon's own shootSound stays as
        // the fallback for anything not migrated.
        eventBus.publish(new BulletFiredEvent(shooter, weapon.shootSound, weapon.muzzleFlashParticle, projectile));

        if (entityManager.hasComponent(shooter, PlayerComponent.class)) {
            eventBus.publish(new pl.shooter.engine.events.CameraShakeEvent(weapon.shakeIntensity, weapon.shakeDuration));
        }
    }

    private void fireRaycast(Entity shooter, ShootEvent event, WeaponComponent weapon, InventoryComponent inv) {
        TransformComponent shooterTransform = entityManager.getComponent(shooter, TransformComponent.class);
        if (shooterTransform == null) return;

        Vector2 muzzlePos = getMuzzleWorldPos(shooter, weapon);
        Vector2 hitPoint = hitPointScratch;
        Entity hitEntity = performRaycast(muzzlePos.x, muzzlePos.y, event.targetX, event.targetY, shooter, weapon.maxRange, hitPoint);
        float visualEndX = hitPoint.x;
        float visualEndY = hitPoint.y;

        if (hitEntity != null) {
            float damage = weapon.fireModes.get("damage") != null ? Float.parseFloat(weapon.fireModes.get("damage")) : 10f;
            entityManager.addComponent(hitEntity, new DamageRequest(shooter.getId(), (int)damage, 0, 0, weapon.id));
        }

        if (entityManager.hasComponent(shooter, PlayerComponent.class)) {
            eventBus.publish(new pl.shooter.engine.events.CameraShakeEvent(weapon.shakeIntensity, weapon.shakeDuration));
        }

        String color = weapon.fireModes.get("laserColor") != null ? weapon.fireModes.get("laserColor") : "#FF0000";
        eventBus.publish(new pl.shooter.engine.events.RaycastEvent(muzzlePos.x, muzzlePos.y, visualEndX, visualEndY, shotSoundFor(weapon), color, weapon.beamWidth));
    }

    private Entity performRaycast(float x1, float y1, float x2, float y2, Entity shooter, float maxRange, Vector2 outHitPoint) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        
        float tx2 = x2;
        float ty2 = y2;
        if (dist > maxRange) {
            float ratio = maxRange / dist;
            tx2 = x1 + dx * ratio;
            ty2 = y1 + dy * ratio;
            dist = maxRange;
        }
        
        outHitPoint.set(tx2, ty2);

        int steps = (int)(dist / 4f);
        if (steps < 1) steps = 1;
        
        for (int i = 1; i <= steps; i++) {
            float tx = x1 + (tx2 - x1) * i / steps;
            float ty = y1 + (ty2 - y1) * i / steps;
            
            if (map != null && !map.isWalkable(tx, ty)) {
                outHitPoint.set(tx, ty);
                return null;
            }
            
            for (Entity entity : entityManager.getEntitiesWithComponents(TransformComponent.class, ColliderComponent.class)) {
                if (entity.equals(shooter)) continue;
                TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
                ColliderComponent c = entityManager.getComponent(entity, ColliderComponent.class);
                if (Vector2.dst(tx, ty, t.x, t.y) < c.radius) {
                    boolean isEnemy = entityManager.hasComponent(entity, AIComponent.class);
                    boolean isPlayer = entityManager.hasComponent(entity, PlayerComponent.class);
                    boolean shooterIsPlayer = entityManager.hasComponent(shooter, PlayerComponent.class);
                    if ((shooterIsPlayer && isEnemy) || (!shooterIsPlayer && isPlayer)) {
                        outHitPoint.set(tx, ty);
                        return entity;
                    }
                }
            }
        }
        return null;
    }

    // Returns the SHARED muzzleScratch, valid only until the next getMuzzleWorldPos call.
    // Read it immediately; never store it across shots (see the scratch-object pattern in
    // docs/ARCHITECTURE.md "Memory Model").
    private Vector2 getMuzzleWorldPos(Entity shooter, WeaponComponent weapon) {
        TransformComponent t = entityManager.getComponent(shooter, TransformComponent.class);
        WeaponMountComponent mount = entityManager.getComponent(shooter, WeaponMountComponent.class);

        float muzzleX = (weapon.muzzleOffset != null) ? weapon.muzzleOffset.getOrDefault("x", 0f) : 0f;
        float muzzleY = (weapon.muzzleOffset != null) ? weapon.muzzleOffset.getOrDefault("y", 0f) : 0f;

        float mountX = (mount != null) ? mount.holdX : 0f;
        float mountY = (mount != null) ? mount.holdY : 0f;

        float totalOffsetX = mountX + muzzleX;
        float totalOffsetY = mountY + muzzleY;

        double rad = Math.toRadians(t.rotation);
        float rotatedX = (float) (totalOffsetX * Math.cos(rad) - totalOffsetY * Math.sin(rad));
        float rotatedY = (float) (totalOffsetX * Math.sin(rad) + totalOffsetY * Math.cos(rad));

        return muzzleScratch.set(t.x + rotatedX, t.y + rotatedY);
    }
}
