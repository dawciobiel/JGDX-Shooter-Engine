package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.branch.Selector;
import com.badlogic.gdx.ai.btree.utils.BehaviorTreeParser;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.ai.BehaviorTreeComponent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.world.GameMap;
import pl.shooter.engine.logging.EngineLoggers;
import org.slf4j.Logger;

import java.util.List;

/**
 * System that executes Behavior Trees for entities.
 */
public class BehaviorTreeSystem extends GameSystem {
    private static final Logger logger = EngineLoggers.ENGINE;
    private final EventBus eventBus;
    private final AssetService assetService;
    private final BehaviorTreeParser<AIBlackboard> parser;
    private final pl.shooter.engine.ai.btree.GlobalBlackboard globalBlackboard;
    private GameMap map;

    public BehaviorTreeSystem(EntityManager entityManager, EventBus eventBus, AssetService assetService) {
        super(entityManager);
        this.eventBus = eventBus;
        this.assetService = assetService;
        this.parser = new BehaviorTreeParser<>(BehaviorTreeParser.DEBUG_NONE);
        this.globalBlackboard = pl.shooter.engine.ai.btree.GlobalBlackboard.getInstance();
    }

    public void setMap(GameMap map) {
        this.map = map;
    }

    public pl.shooter.engine.ai.btree.GlobalBlackboard getGlobalBlackboard() {
        return globalBlackboard;
    }

    @Override
    public void update(float deltaTime) {
        List<Entity> entities = entityManager.getEntitiesWithComponents(BehaviorTreeComponent.class);

        for (Entity entity : entities) {
            BehaviorTreeComponent btc = entityManager.getComponent(entity, BehaviorTreeComponent.class);

            // Lazy initialization of the tree
            if (btc.tree == null && btc.treePaths != null && !btc.treePaths.isEmpty()) {
                initializeTree(entity, btc);
            }

            if (btc.tree != null) {
                // pl.shooter.engine.logging.EngineLoggers.ENGINE.debug("Stepping tree for entity {}", entity.getId());
                btc.tree.step();

                // Update rotation based on velocity (if available)
                var transform = entityManager.getComponent(entity, pl.shooter.engine.ecs.components.TransformComponent.class);
                var velocity = entityManager.getComponent(entity, pl.shooter.engine.ecs.components.VelocityComponent.class);
                if (transform != null && velocity != null && (Math.abs(velocity.vx) > 0.1f || Math.abs(velocity.vy) > 0.1f)) {
                    transform.rotation = (float) Math.toDegrees(Math.atan2(velocity.vy, velocity.vx));
                }
            }
        }
    }

    private void initializeTree(Entity entity, BehaviorTreeComponent btc) {
        try {
            Selector<AIBlackboard> rootSelector = new Selector<>();
            
            for (String path : btc.treePaths) {
                String resolvedPath = assetService.resolvePath(path, "ai");
                if (resolvedPath == null) {
                    throw new IllegalStateException("Behavior Tree file not found: " + path);
                }
                
                // Parse the sub-tree
                BehaviorTree<AIBlackboard> subTree = parser.parse(Gdx.files.internal(resolvedPath), new AIBlackboard(entity, entityManager, eventBus, globalBlackboard, map));
                
                // Add the subtree's root to our main selector
                rootSelector.addChild(subTree.getChild(0));
            }
            
            btc.tree = new BehaviorTree<>(rootSelector, new AIBlackboard(entity, entityManager, eventBus, globalBlackboard, map));
        } catch (Exception e) {
            logger.error("Failed to load and compose Behavior Trees: {}", btc.treePaths, e);
            btc.treePaths.clear(); // Prevent retrying every frame
        }
    }
}
