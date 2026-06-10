package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.utils.BehaviorTreeParser;
import pl.shooter.engine.assets.AssetService;
import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.ai.BehaviorTreeComponent;
import pl.shooter.engine.events.EventBus;

import java.util.List;

/**
 * System that executes Behavior Trees for entities.
 */
public class BehaviorTreeSystem extends GameSystem {
    private final EventBus eventBus;
    private final AssetService assetService;
    private final BehaviorTreeParser<AIBlackboard> parser;
    private final pl.shooter.engine.ai.btree.GlobalBlackboard globalBlackboard;

    public BehaviorTreeSystem(EntityManager entityManager, EventBus eventBus, AssetService assetService) {
        super(entityManager);
        this.eventBus = eventBus;
        this.assetService = assetService;
        this.parser = new BehaviorTreeParser<>(BehaviorTreeParser.DEBUG_NONE);
        this.globalBlackboard = pl.shooter.engine.ai.btree.GlobalBlackboard.getInstance();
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
            if (btc.tree == null && btc.treePath != null && !btc.treePath.isEmpty()) {
                initializeTree(entity, btc);
            }

            if (btc.tree != null) {
                btc.tree.step();
            }
        }
    }

    private void initializeTree(Entity entity, BehaviorTreeComponent btc) {
        try {
            String resolvedPath = assetService.resolvePath(btc.treePath, "ai");
            if (resolvedPath == null) {
                throw new IllegalStateException("Behavior Tree file not found: " + btc.treePath);
            }
            
            BehaviorTree<AIBlackboard> tree = parser.parse(Gdx.files.internal(resolvedPath), new AIBlackboard(entity, entityManager, eventBus, globalBlackboard));
            btc.tree = tree;
        } catch (Exception e) {
            System.err.println("Failed to load Behavior Tree: " + btc.treePath + ". Error: " + e.getMessage());
            btc.treePath = null; // Prevent retrying every frame
        }
    }
}
