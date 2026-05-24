package pl.shooter.engine.ecs.systems;

import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.world.GameMap;

import java.util.List;

/**
 * Handles entity movement and wall collision.
 *
 * <p><b>Non-projectile entities</b> (PLAYER, ENEMY) use <em>axis-separated sliding collision</em>:
 * each axis is tested independently against the tile map, so knockback is absorbed by walls
 * instead of tunneling through them, and entities slide along walls naturally.</p>
 *
 * <p><b>Projectile entities</b> use a dedicated sub-stepping path ({@link #handleProjectileMovement})
 * that performs radius-aware wall detection and dispatches impact behaviour based on
 * {@link ProjectileComponent.Behavior}:
 * <ul>
 *   <li>STANDARD / PIERCING / EXPLODING / SPLITTING – instant death on wall contact</li>
 *   <li>BOUNCING – axis-separated velocity reflection with energy damping; dies after
 *       {@code maxBounces} bounces or when the optional {@code fuseTimer} expires</li>
 * </ul>
 * </p>
 */
public class MovementSystem extends GameSystem {
    private final GameMap map;
    private final ConfigService configService;

    public MovementSystem(EntityManager entityManager, GameMap map, ConfigService configService) {
        super(entityManager);
        this.map = map;
        this.configService = configService;
    }

    @Override
    public void update(float deltaTime) {
        List<Entity> entities = entityManager.getEntitiesWithComponents(
                TransformComponent.class,
                VelocityComponent.class
        );

        for (Entity entity : entities) {
            TransformComponent t = entityManager.getComponent(entity, TransformComponent.class);
            VelocityComponent v = entityManager.getComponent(entity, VelocityComponent.class);

            // Update stun timer and apply knockback damping
            if (v.stunTimer > 0) {
                v.stunTimer -= deltaTime;

                float damping = (configService != null) ? configService.getPhysicsConfig().knockbackDamping : 0.9f;
                v.vx *= damping;
                v.vy *= damping;

                // Zero out very small velocities to provide a clean stop
                if (Math.abs(v.vx) < 1f && Math.abs(v.vy) < 1f) {
                    v.vx = 0;
                    v.vy = 0;
                }
            }

            float dx = v.vx * v.terrainMultiplier * deltaTime;
            float dy = v.vy * v.terrainMultiplier * deltaTime;

            // --- Projectiles: dedicated path, always 'continue' after ---
            if (entityManager.hasComponent(entity, ProjectileComponent.class)) {
                handleProjectileMovement(entity, t, v, dx, dy, deltaTime);
                continue;
            }

            // --- Non-projectile entities: axis-separated wall sliding ---
            // Each axis is tested independently so entities slide along walls
            // instead of stopping completely or tunneling through them.
            // This prevents knockback from pushing characters through solid tiles.
            if (dx != 0 || dy != 0) {
                float radius = getColliderRadius(entity);

                // X axis
                boolean blockedX = isBlockedByWall(t.x + dx, t.y, radius);
                if (!blockedX) {
                    t.x += dx;
                } else {
                    // Try sliding if blocked
                    if (!isBlockedByWall(t.x, t.y + dy, radius)) {
                         // Prefer Y slide
                    } else {
                         v.vx = 0;
                    }
                }

                // Y axis
                boolean blockedY = isBlockedByWall(t.x, t.y + dy, radius);
                if (!blockedY) {
                    t.y += dy;
                } else {
                     // Try sliding if blocked
                     if (!isBlockedByWall(t.x + dx, t.y, radius)) {
                         // Prefer X slide
                     } else {
                         v.vy = 0;
                     }
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Projectile movement
    // -------------------------------------------------------------------------

    /**
     * Moves a projectile using sub-stepping with radius-aware wall detection.
     *
     * <p>Unlike the old center-only sub-step check, each sub-step probes the full
     * collider boundary (4 cardinal points), so a fast projectile can no longer
     * slip past a thin wall when its centre misses the tile.</p>
     *
     * <p>On wall contact the behaviour branches on {@link ProjectileComponent.Behavior}:
     * BOUNCING reflects velocity per-axis; all others trigger instant death.</p>
     *
     * <p>The optional {@link ProjectileComponent#fuseTimer} is also decremented here;
     * when it reaches zero the projectile is killed regardless of wall contact.</p>
     */
    private void handleProjectileMovement(Entity entity, TransformComponent t,
                                          VelocityComponent v, float dx, float dy,
                                          float deltaTime) {
        ProjectileComponent pc = entityManager.getComponent(entity, ProjectileComponent.class);
        if (pc == null || pc.hasImpacted) return;

        // --- Fuse timer ---
        if (pc.fuseTimer > 0) {
            pc.fuseTimer -= deltaTime;
            if (pc.fuseTimer <= 0) {
                killProjectile(entity, pc, v);
                return;
            }
        }

        if (dx == 0 && dy == 0) return;

        float radius = getColliderRadius(entity);

        // Number of sub-steps scales with movement magnitude to prevent tunneling.
        // Minimum 3 steps; increases for fast projectiles relative to their radius.
        float stepSize = Math.max(radius > 0 ? radius * 0.5f : 4f, 1f);
        int steps = Math.max(3, (int) (Math.max(Math.abs(dx), Math.abs(dy)) / stepSize) + 1);
        float stepDx = dx / steps;
        float stepDy = dy / steps;

        for (int i = 0; i < steps; i++) {
            float nextX = t.x + stepDx;
            float nextY = t.y + stepDy;

            boolean blockedX  = isBlockedByWall(nextX,  t.y,   radius);
            boolean blockedY  = isBlockedByWall(t.x,    nextY, radius);
            // Corner case: diagonal move blocked even when individual axes are not
            boolean blockedXY = !blockedX && !blockedY && isBlockedByWall(nextX, nextY, radius);

            if (!blockedX && !blockedY && !blockedXY) {
                // Free to move this sub-step
                t.x = nextX;
                t.y = nextY;
            } else {
                // Wall contact – dispatch by behavior
                if (pc.behavior == ProjectileComponent.Behavior.BOUNCING) {
                    handleBounce(entity, pc, v, blockedX, blockedY, blockedXY);
                    // After bounce the remaining sub-steps use the reflected velocity;
                    // let the next frame handle the rest to keep the logic simple.
                    break;
                } else {
                    // STANDARD, PIERCING (wall), EXPLODING stub, SPLITTING stub
                    killProjectile(entity, pc, v);
                    return;
                }
            }
        }
    }

    /**
     * Reflects the projectile's velocity off the wall using axis-separated physics
     * and applies bounce damping. Kills the projectile when {@code maxBounces} is reached.
     */
    private void handleBounce(Entity entity, ProjectileComponent pc, VelocityComponent v,
                               boolean blockedX, boolean blockedY, boolean blockedXY) {
        if (blockedX || blockedXY) {
            v.vx = -v.vx * pc.bounceDamping;
        }
        if (blockedY || blockedXY) {
            v.vy = -v.vy * pc.bounceDamping;
        }

        pc.bounceCount++;

        if (pc.bounceCount >= pc.maxBounces) {
            killProjectile(entity, pc, v);
        }
    }

    /**
     * Marks a projectile as impacted and schedules its removal via fatal {@link DamageRequest}.
     */
    private void killProjectile(Entity entity, ProjectileComponent pc, VelocityComponent v) {
        pc.hasImpacted = true;
        entityManager.addComponent(entity, new DamageRequest(-1, DamageSystem.FATAL_DAMAGE));
        v.vx = 0;
        v.vy = 0;
    }

    // -------------------------------------------------------------------------
    // Wall detection helpers
    // -------------------------------------------------------------------------

    /**
     * Returns the collision radius of the entity, or {@code 0} if it has no collider.
     */
    private float getColliderRadius(Entity entity) {
        ColliderComponent collider = entityManager.getComponent(entity, ColliderComponent.class);
        return (collider != null) ? collider.radius : 0f;
    }

    /**
     * Returns {@code true} if the circular area at ({@code x}, {@code y}) with the given
     * {@code radius} overlaps a non-walkable tile.
     *
     * <p>Four cardinal probe points on the collider boundary are checked. This is sufficient
     * for axis-aligned walls (typical tiled/JSON maps) and avoids the cost of a full circle
     * sweep.</p>
     *
     * <p>When {@code radius} is {@code 0} (entity has no collider) only the centre is tested.</p>
     */
    private boolean isBlockedByWall(float x, float y, float radius) {
        if (!map.isWalkable(x, y)) return true;
        if (radius <= 0f) return false;

        // Low precision for small objects (projectiles) - only 4 cardinal points
        if (radius < 10f) {
            if (!map.isWalkable(x + radius, y)) return true;
            if (!map.isWalkable(x - radius, y)) return true;
            if (!map.isWalkable(x, y + radius)) return true;
            if (!map.isWalkable(x, y - radius)) return true;
            return false;
        }

        // High precision (8 points) only for large units like Bosses/Player
        if (!map.isWalkable(x + radius, y)) return true;
        if (!map.isWalkable(x - radius, y)) return true;
        if (!map.isWalkable(x, y + radius)) return true;
        if (!map.isWalkable(x, y - radius)) return true;
        
        float diag = radius * 0.7071f;
        if (!map.isWalkable(x + diag, y + diag)) return true;
        if (!map.isWalkable(x - diag, y + diag)) return true;
        if (!map.isWalkable(x + diag, y - diag)) return true;
        if (!map.isWalkable(x - diag, y - diag)) return true;

        return false;
    }
}
