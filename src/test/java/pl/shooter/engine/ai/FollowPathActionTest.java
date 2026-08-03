package pl.shooter.engine.ai;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.Task;
import com.badlogic.gdx.ai.btree.utils.BehaviorTreeParser;
import com.badlogic.gdx.ai.pfa.DefaultGraphPath;
import com.badlogic.gdx.ai.steer.behaviors.FollowPath;
import com.badlogic.gdx.ai.steer.behaviors.Seek;
import com.badlogic.gdx.files.FileHandle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;

import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ai.btree.GlobalBlackboard;
import pl.shooter.engine.ai.btree.actions.FollowPathAction;
import pl.shooter.engine.ai.pathfinding.Node;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Covers {@link FollowPathAction}, which lets a behaviour tree walk a route instead of heading
 * straight at its target.
 * <p>
 * Written alongside the action, for a subsystem that was doing all its work for nothing. Path
 * following lived only in the legacy {@code AISystem}, which skips every entity carrying a
 * {@code BehaviorTreeComponent} — and nine of the ten enemy prefabs carry one. So
 * {@code PathfindingSystem} computed A* routes for all of them on a timer and <b>every result was
 * discarded</b>; the only unit that ever walked a path was the slow test target, the last prefab on
 * the legacy path. A whole navigation subsystem was being kept nominally alive by a training dummy.
 */
class FollowPathActionTest {

    private static final float TILE = 32f;

    private com.badlogic.gdx.Files originalFiles;
    private EntityManager entityManager;
    private Entity unit;
    private AIComponent ai;
    private SteeringComponent steering;
    private AIBlackboard blackboard;

    @BeforeEach
    void setUp() {
        originalFiles = Gdx.files;
        com.badlogic.gdx.Files files = mock(com.badlogic.gdx.Files.class);
        when(files.internal(anyString()))
                .thenAnswer(invocation -> new FileHandle(new File(invocation.getArgument(0).toString())));
        Gdx.files = files;

        entityManager = new EntityManager();
        unit = entityManager.createEntity();

        TransformComponent transform = new TransformComponent(0, 0);
        VelocityComponent velocity = new VelocityComponent();
        velocity.baseSpeed = 100f;
        steering = new SteeringComponent();
        steering.transform = transform;
        steering.velocity = velocity;
        ai = new AIComponent(AIComponent.Behavior.CHASE, 350f);

        entityManager.addComponent(unit, transform);
        entityManager.addComponent(unit, velocity);
        entityManager.addComponent(unit, steering);
        entityManager.addComponent(unit, ai);

        blackboard = new AIBlackboard(unit, entityManager, null, GlobalBlackboard.getInstance(), null);
    }

    @AfterEach
    void tearDown() {
        Gdx.files = originalFiles;
    }

    /** Fills {@code currentPath} the way {@code PathfindingSystem} does. */
    private void givePath(int... coordinates) {
        DefaultGraphPath<Node> path = new DefaultGraphPath<>();
        for (int i = 0; i < coordinates.length; i += 2) {
            path.add(new Node(coordinates[i], coordinates[i + 1], i / 2));
        }
        ai.currentPath = path;
        ai.pathUpdated = true;
    }

    /** Runs the action alone, outside any tree. */
    private Task.Status execute() {
        FollowPathAction action = new FollowPathAction();
        BehaviorTree<AIBlackboard> tree = new BehaviorTree<>(action, blackboard);
        tree.step();
        return action.getStatus();
    }

    @Test
    void itWalksThePathWhenThereIsOne() {
        givePath(0, 0, 3, 0, 3, 4);

        assertEquals(Task.Status.RUNNING, execute());
        assertInstanceOf(FollowPath.class, steering.behavior);
    }

    @Test
    void itFailsWithNoPathSoTheTreeCanFallBackToChasing() {
        // The contract the trees rely on. A one-node path is the cell the unit already occupies,
        // so it counts as nothing to walk.
        givePath(7, 7);

        assertEquals(Task.Status.FAILED, execute());
    }

    @Test
    void itSetsTheSpeedFromBaseSpeedAndTheMultiplier() {
        givePath(0, 0, 1, 0);
        FollowPathAction action = new FollowPathAction();
        action.speedMultiplier = 1.5f;
        new BehaviorTree<>(action, blackboard).step();

        assertEquals(150f, steering.maxLinearSpeed, 0.001f, "baseSpeed 100 x 1.5");
    }

    @Test
    void itDoesNotRebuildTheBehaviourWhileThePathIsUnchanged() {
        // The subtle one. Rebuilding FollowPath every tick restarts the traversal, and the unit
        // crawls on the spot instead of moving along the route — a bug that looks like slow AI
        // rather than a broken behaviour, which is why it is asserted rather than assumed.
        givePath(0, 0, 3, 0, 3, 4);

        FollowPathAction action = new FollowPathAction();
        BehaviorTree<AIBlackboard> tree = new BehaviorTree<>(action, blackboard);
        tree.step();
        Object first = steering.behavior;
        tree.step();

        assertSame(first, steering.behavior, "the steering behaviour was rebuilt for no reason");
    }

    @Test
    void aNewPathReplacesTheOldBehaviour() {
        givePath(0, 0, 3, 0);
        FollowPathAction action = new FollowPathAction();
        BehaviorTree<AIBlackboard> tree = new BehaviorTree<>(action, blackboard);
        tree.step();
        Object first = steering.behavior;

        givePath(0, 0, 0, 5, 6, 5);
        tree.step();

        assertInstanceOf(FollowPath.class, steering.behavior);
        org.junit.jupiter.api.Assertions.assertNotSame(first, steering.behavior,
                "a recomputed route must be picked up, or the unit walks the stale one");
    }

    @Test
    void theSharedChaseTreePrefersThePathAndFallsBackToSeek() {
        // End-to-end through the real file, because the ordering inside it is the whole point:
        // followPath sits above chasePlayer, so pathfinding is used when available and ignored
        // when not. Get that order wrong and the routes go back to being computed and discarded.
        Entity player = entityManager.createEntity();
        entityManager.addComponent(player, new PlayerComponent());
        entityManager.addComponent(player, new TransformComponent(200, 0));

        BehaviorTreeParser<AIBlackboard> parser = new BehaviorTreeParser<>(BehaviorTreeParser.DEBUG_NONE);

        givePath(0, 0, 3, 0, 3, 4);
        parser.parse(Gdx.files.internal("assets/entities/ai/chase_only.tree"), blackboard).step();
        assertInstanceOf(FollowPath.class, steering.behavior, "with a route it must walk the route");

        steering.behavior = null;
        ai.currentPath = new DefaultGraphPath<>();
        AIBlackboard fresh = new AIBlackboard(
                unit, entityManager, null, GlobalBlackboard.getInstance(), null);
        parser.parse(Gdx.files.internal("assets/entities/ai/chase_only.tree"), fresh).step();
        assertInstanceOf(Seek.class, steering.behavior, "with no route it must still come for you");
    }
}
