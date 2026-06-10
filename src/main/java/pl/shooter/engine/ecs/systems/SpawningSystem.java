package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import pl.shooter.engine.ai.btree.GlobalBlackboard;
import pl.shooter.engine.ecs.*;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.world.GameMap;
import java.util.List;

/**
 * System responsible for spawning new entities (enemies) based on SpawnerComponents.
 * Supports POINT, REGION, and RANDOM_NEAR_PLAYER spawning strategies.
 */
public class SpawningSystem extends GameSystem {
    private final EntityFactory entityFactory;
    private final GameMap map;
    private final EventBus eventBus;
    private final GlobalBlackboard globalBlackboard;

    public SpawningSystem(EntityManager entityManager, EntityFactory entityFactory, GameMap map, EventBus eventBus, GlobalBlackboard globalBlackboard) {
        super(entityManager);
        this.entityFactory = entityFactory;
        this.map = map;
        this.eventBus = eventBus;
        this.globalBlackboard = globalBlackboard;
        
        // Subscribe to death events to keep track of active spawned entities
        this.eventBus.subscribe(DeathEvent.class, this::onEntityDeath);
    }

    private void onEntityDeath(DeathEvent event) {
        int victimId = event.victim.getId();
        for (Entity spawnerEntity : entityManager.getEntitiesWithComponents(SpawnerComponent.class)) {
            SpawnerComponent spawner = entityManager.getComponent(spawnerEntity, SpawnerComponent.class);
            spawner.activeSpawnedEntities.remove(Integer.valueOf(victimId));
        }
    }

    @Override
    public void update(float deltaTime) {
        int currentWave = getCurrentWave();

        for (Entity spawnerEntity : entityManager.getEntitiesWithComponents(SpawnerComponent.class, TransformComponent.class)) {
            SpawnerComponent spawner = entityManager.getComponent(spawnerEntity, SpawnerComponent.class);
            TransformComponent transform = entityManager.getComponent(spawnerEntity, TransformComponent.class);

            if (!spawner.active) {
                // Log only occasionally to avoid spam
                if (MathUtils.randomBoolean(0.01f)) EngineLoggers.ENGINE.debug("Spawner {} skipped: inactive", spawnerEntity.getId());
                continue;
            }
            if (currentWave < spawner.minWave) {
                if (MathUtils.randomBoolean(0.01f)) EngineLoggers.ENGINE.debug("Spawner {} skipped: current wave {} < min wave {}", spawnerEntity.getId(), currentWave, spawner.minWave);
                continue;
            }

            // Check if spawner requires player to be sighted first
            if (spawner.requiresSighting) {
                pl.shooter.engine.ai.btree.GlobalBlackboard gb = pl.shooter.engine.ai.btree.GlobalBlackboard.getInstance();
                Vector2 playerPos = gb.get(pl.shooter.engine.ai.btree.GlobalBlackboard.PLAYER_LAST_POS, Vector2.class);
                if (playerPos == null) {
                    if (MathUtils.randomBoolean(0.01f)) EngineLoggers.ENGINE.debug("Spawner {} skipped: requiresSighting=true but Player not in Blackboard [Ref: {}]", spawnerEntity.getId(), System.identityHashCode(gb));
                    continue;
                }
            }
            
            // Check if spawner is exhausted
            if (spawner.totalToSpawn != -1 && spawner.spawnedCount >= spawner.totalToSpawn) {
                if (spawner.activeSpawnedEntities.isEmpty()) {
                    EngineLoggers.ENGINE.debug("Spawner {} exhausted and all units dead. Deactivating.", spawnerEntity.getId());
                    spawner.active = false;
                }
                continue;
            }

            spawner.timer += deltaTime;
            if (spawner.timer >= spawner.interval) {
                // Secondary cleanup of dead entities just in case
                spawner.activeSpawnedEntities.removeIf(id -> entityManager.getEntityById(id) == null);

                if (spawner.activeSpawnedEntities.size() < spawner.maxActive) {
                    EngineLoggers.ENGINE.debug("Spawner {} TRYING TO SPAWN: active={}, max={}", spawnerEntity.getId(), spawner.activeSpawnedEntities.size(), spawner.maxActive);
                    spawn(spawnerEntity, spawner, transform);
                    spawner.timer = 0;
                } else {
                    if (MathUtils.randomBoolean(0.01f)) EngineLoggers.ENGINE.debug("Spawner {} skipped: maxActive limit reached ({})", spawnerEntity.getId(), spawner.maxActive);
                }
            }
            
            // Check for player position notification for interval adjustment
            Vector2 playerPos = globalBlackboard.get(GlobalBlackboard.PLAYER_LAST_POS, Vector2.class);
            if (playerPos != null) {
                float dist = Vector2.dst(transform.x, transform.y, playerPos.x, playerPos.y);
                if (dist <= spawner.alertRange) {
                    if (spawner.interval != spawner.alertInterval) {
                        EngineLoggers.ENGINE.debug("Spawner {} entering ALERT state (interval {} -> {})", spawnerEntity.getId(), spawner.interval, spawner.alertInterval);
                    }
                    spawner.interval = spawner.alertInterval;
                } else {
                    spawner.interval = spawner.originalInterval;
                }
            }
        }
    }

    private int getCurrentWave() {
        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, ScoreComponent.class);
        if (players.isEmpty()) return 0;
        ScoreComponent score = entityManager.getComponent(players.getFirst(), ScoreComponent.class);
        return score != null ? score.wave : 0;
    }

    private void spawn(Entity spawnerEntity, SpawnerComponent spawner, TransformComponent transform) {
        if (spawner.entityPool.isEmpty()) return;

        String prefabPath = spawner.entityPool.get(MathUtils.random(spawner.entityPool.size() - 1));
        float spawnX = transform.x;
        float spawnY = transform.y;

        switch (spawner.type) {
            case POINT:
                // transform.x, transform.y are already set
                break;
            case REGION:
                spawnX = transform.x + MathUtils.random(-spawner.width / 2, spawner.width / 2);
                spawnY = transform.y + MathUtils.random(-spawner.height / 2, spawner.height / 2);
                break;
            case RANDOM_NEAR_PLAYER:
                TransformComponent playerTrans = getPlayerTransform();
                if (playerTrans == null) return;
                
                int attempts = 0;
                do {
                    float angle = MathUtils.random(0, 360);
                    float distance = MathUtils.random(spawner.minRadius, spawner.maxRadius);
                    spawnX = playerTrans.x + MathUtils.cosDeg(angle) * distance;
                    spawnY = playerTrans.y + MathUtils.sinDeg(angle) * distance;
                    attempts++;
                } while (!map.isWalkable(spawnX, spawnY) && attempts < 20);
                
                if (attempts >= 20) return; // Failed to find a spot
                break;
        }

        Entity spawned = entityFactory.createEnemy(EntityRole.ENEMY, prefabPath, spawnX, spawnY);
        if (spawned != null) {
            spawner.activeSpawnedEntities.add(spawned.getId());
            spawner.spawnedCount++;
            EngineLoggers.ENGINE.debug("Spawner {} spawned entity {} at ({}, {})", spawnerEntity.getId(), spawned.getId(), spawnX, spawnY);
        }
    }

    private TransformComponent getPlayerTransform() {
        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class);
        if (players.isEmpty()) return null;
        return entityManager.getComponent(players.getFirst(), TransformComponent.class);
    }
}
