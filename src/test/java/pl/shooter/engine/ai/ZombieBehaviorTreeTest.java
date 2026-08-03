package pl.shooter.engine.ai;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.utils.BehaviorTreeParser;
import com.badlogic.gdx.ai.steer.behaviors.Arrive;
import com.badlogic.gdx.ai.steer.behaviors.Seek;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;

import pl.shooter.engine.ai.btree.AIBlackboard;
import pl.shooter.engine.ai.btree.GlobalBlackboard;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;
import pl.shooter.engine.ecs.components.ai.BehaviorTreeComponent;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Runs the two zombie behaviour trees and checks a zombie moves towards a player it can see.
 * <p>
 * This exists because it did not. {@code zombie_standard.tree} — used by the shambler, the telepath,
 * the shouter and, until now, the runner — had {@code sequence { canSeePlayer, spottedPlayer }} as
 * the <b>first</b> branch of its root selector. {@code SpottedPlayerAction} returns
 * {@code SUCCEEDED}, so that branch ended the whole selector and the branch holding
 * {@code chasePlayer} never ran while the player was in sight.
 * <p>
 * Measured before the fix, with the player 200 units away and {@code detectRange} 400:
 * {@code steering.behavior} stayed {@code null} — complete stillness. Move the player out to 900 and
 * it became {@code Seek}. The behaviour was exactly inverted: <b>a zombie froze when it saw you and
 * gave chase once it lost you</b>. Nothing logged it, no test covered it, and standing still is easy
 * to read as an idle animation.
 * <p>
 * The trap generalises past this one file, which is why the assertions are written per behaviour
 * rather than per tree: a pure side-effect node returning {@code SUCCEEDED} inside a selector
 * silently swallows every branch below it.
 */
class ZombieBehaviorTreeTest {

    private static final String STANDARD = "assets/entities/ai/zombie_standard.tree";
    private static final String RUNNER = "assets/entities/ai/zombie_runner.tree";

    private static final float DETECT_RANGE = 400f;

    private com.badlogic.gdx.Files originalFiles;
    private EntityManager entityManager;
    private Entity zombie;
    private Entity player;
    private SteeringComponent steering;

    @BeforeEach
    void setUp() {
        originalFiles = Gdx.files;
        com.badlogic.gdx.Files files = mock(com.badlogic.gdx.Files.class);
        when(files.internal(anyString()))
                .thenAnswer(invocation -> new FileHandle(new File(invocation.getArgument(0).toString())));
        Gdx.files = files;

        entityManager = new EntityManager();
        zombie = zombie(0, 0);
        steering = entityManager.getComponent(zombie, SteeringComponent.class);

        player = entityManager.createEntity();
        entityManager.addComponent(player, new PlayerComponent());
        entityManager.addComponent(player, new TransformComponent(0, 0));
    }

    @AfterEach
    void tearDown() {
        Gdx.files = originalFiles;
    }

    /** A zombie at full health with everything the trees touch. */
    private Entity zombie(float x, float y) {
        Entity entity = entityManager.createEntity();
        TransformComponent transform = new TransformComponent(x, y);
        VelocityComponent velocity = new VelocityComponent();
        velocity.baseSpeed = 220f;
        SteeringComponent steer = new SteeringComponent();
        steer.transform = transform;
        steer.velocity = velocity;
        HealthComponent health = new HealthComponent();
        health.hp = 60;
        health.maxHp = 60;

        entityManager.addComponent(entity, transform);
        entityManager.addComponent(entity, velocity);
        entityManager.addComponent(entity, steer);
        entityManager.addComponent(entity, health);
        entityManager.addComponent(entity, new AIComponent(AIComponent.Behavior.WANDER, DETECT_RANGE));
        return entity;
    }

    /** Parses a tree from disk exactly as {@code BehaviorTreeSystem} does, and steps it once. */
    private AIBlackboard run(String treePath, Entity entity, java.util.function.Consumer<AIBlackboard> prepare) {
        BehaviorTreeParser<AIBlackboard> parser = new BehaviorTreeParser<>(BehaviorTreeParser.DEBUG_NONE);
        AIBlackboard blackboard = new AIBlackboard(
                entity, entityManager, null, GlobalBlackboard.getInstance(), null);
        if (prepare != null) prepare.accept(blackboard);
        BehaviorTree<AIBlackboard> tree = parser.parse(Gdx.files.internal(treePath), blackboard);
        tree.step();
        return blackboard;
    }

    private AIBlackboard run(String treePath) {
        return run(treePath, zombie, null);
    }

    private void putPlayerAt(float x) {
        entityManager.getComponent(player, TransformComponent.class).x = x;
    }

    @Test
    void theStandardZombieChasesAPlayerItCanSee() {
        putPlayerAt(DETECT_RANGE / 2);

        run(STANDARD);

        assertInstanceOf(Seek.class, steering.behavior,
                "the regression this test was written for: it used to stand perfectly still");
    }

    @Test
    void theRunnerChasesAPlayerItCanSee() {
        putPlayerAt(DETECT_RANGE / 2);

        run(RUNNER);

        assertInstanceOf(Seek.class, steering.behavior);
    }

    @Test
    void theStandardZombieStillPursuesARememberedTarget() {
        // Out of sight, but the target was seen before. This worked before the fix and must keep
        // working: it is why a zombie follows you after you break line of sight.
        putPlayerAt(DETECT_RANGE * 3);

        run(STANDARD, zombie, blackboard -> blackboard.target = player);

        assertInstanceOf(Seek.class, steering.behavior);
    }

    @Test
    void spottingThePlayerStillSharesThePositionGlobally() {
        // The fix moved spottedPlayer inside the chase sequence. If that had cost the side effect,
        // the shouter and the telepath would have nothing to broadcast — the chase would work and
        // the co-operation would quietly stop.
        GlobalBlackboard global = GlobalBlackboard.getInstance();
        global.put(GlobalBlackboard.PLAYER_LAST_POS, new Vector2(-999, -999));
        Vector2 stale = global.get(GlobalBlackboard.PLAYER_LAST_POS, Vector2.class);

        putPlayerAt(DETECT_RANGE / 2);
        run(STANDARD);

        Vector2 shared = global.get(GlobalBlackboard.PLAYER_LAST_POS, Vector2.class);
        assertNotNull(shared);
        assertNotSame(stale, shared, "the sighting was not published while chasing");
        assertInstanceOf(Seek.class, steering.behavior, "and it chased at the same time");
    }

    @Test
    void theRunnerAlertsANearbyAllyAboutThePlayer() {
        // The alerting half of what the runner's own tree adds. An ally only hears it if it carries a
        // BehaviorTreeComponent with a parsed tree, because that is where AlertAlliesAction reaches
        // for the ally's blackboard.
        Entity ally = zombie(100, 0);
        BehaviorTreeParser<AIBlackboard> parser = new BehaviorTreeParser<>(BehaviorTreeParser.DEBUG_NONE);
        AIBlackboard allyBlackboard = new AIBlackboard(
                ally, entityManager, null, GlobalBlackboard.getInstance(), null);
        BehaviorTreeComponent allyTree = new BehaviorTreeComponent();
        allyTree.tree = parser.parse(Gdx.files.internal(STANDARD), allyBlackboard);
        entityManager.addComponent(ally, allyTree);

        putPlayerAt(DETECT_RANGE / 2);
        run(RUNNER);

        assertNotNull(allyBlackboard.investigationPos,
                "the ally was not told where the player is, so alertAllies never reached it");
    }

    @Test
    void theRunnerInvestigatesAPositionSomebodyElseReported() {
        // The listening half, and the reason the runner's tree was extended rather than left alone:
        // the old version had no investigate branch at all, so a runner ignored the shouter and the
        // telepath entirely — the fastest enemy in the game was the one that never came when called.
        putPlayerAt(DETECT_RANGE * 3);

        run(RUNNER, zombie, blackboard -> blackboard.investigationPos = new Vector2(500, 500));

        assertInstanceOf(Arrive.class, steering.behavior,
                "a reported position must be walked to, not ignored");
    }
}
