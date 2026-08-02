package pl.shooter.engine.ai;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ai.btree.BehaviorTree;
import com.badlogic.gdx.ai.btree.utils.BehaviorTreeParser;
import com.badlogic.gdx.ai.steer.behaviors.Flee;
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
import pl.shooter.engine.ecs.components.IntentComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.SteeringComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.VelocityComponent;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Runs the marksman's real behaviour tree and checks it does what its name claims.
 * <p>
 * {@link BehaviorTreeWiringTest} proves the tree is wired and shaped correctly, but not that it
 * behaves — and the two failure modes here are both silent. A syntax error in the {@code .tree} is
 * caught by {@code BehaviorTreeSystem}, logged once, and then {@code treePaths} is cleared; since
 * {@code AISystem} skips any entity that merely <em>has</em> a {@code BehaviorTree} component, the
 * enemy ends up completely inert, and the only trace is one line in the log. Watching the game does
 * not reliably catch it either: the marksman draws from the shared zombie atlas, so it looks
 * identical to a melee zombie standing still.
 * <p>
 * So the tree is parsed from disk exactly as the engine parses it, and stepped against real
 * components. No OpenGL is involved; only {@code Gdx.files} is needed, and it is mocked to hand back
 * real files.
 */
class MarksmanBehaviorTreeTest {

    private static final String TREE = "assets/entities/ai/zombie_marksman.tree";

    /** From the tree: {@code kite minRange:250 maxRange:550}, and {@code detectRange} 700. */
    private static final float MIN_RANGE = 250f;
    private static final float MAX_RANGE = 550f;
    private static final float DETECT_RANGE = 700f;

    private com.badlogic.gdx.Files originalFiles;
    private EntityManager entityManager;
    private Entity marksman;
    private Entity player;

    @BeforeEach
    void setUp() {
        originalFiles = Gdx.files;
        com.badlogic.gdx.Files files = mock(com.badlogic.gdx.Files.class);
        // Paths in prefabs are full paths from the repository root, which is also the working
        // directory for tests, so handing back a plain File is enough.
        when(files.internal(anyString()))
                .thenAnswer(invocation -> new FileHandle(new File(invocation.getArgument(0).toString())));
        Gdx.files = files;

        entityManager = new EntityManager();

        marksman = entityManager.createEntity();
        TransformComponent transform = new TransformComponent(0, 0);
        VelocityComponent velocity = new VelocityComponent();
        velocity.baseSpeed = 100f;
        SteeringComponent steering = new SteeringComponent();
        steering.transform = transform;
        steering.velocity = velocity;
        entityManager.addComponent(marksman, transform);
        entityManager.addComponent(marksman, velocity);
        entityManager.addComponent(marksman, steering);
        entityManager.addComponent(marksman, new AIComponent(AIComponent.Behavior.WANDER, DETECT_RANGE));

        player = entityManager.createEntity();
        entityManager.addComponent(player, new PlayerComponent());
        entityManager.addComponent(player, new TransformComponent(0, 0));
    }

    @AfterEach
    void tearDown() {
        Gdx.files = originalFiles;
    }

    /** Puts the player at the given distance along +x and runs one tick of the real tree. */
    private void stepWithPlayerAt(float distance) {
        entityManager.getComponent(player, TransformComponent.class).x = distance;

        BehaviorTreeParser<AIBlackboard> parser = new BehaviorTreeParser<>(BehaviorTreeParser.DEBUG_NONE);
        AIBlackboard blackboard = new AIBlackboard(
                marksman, entityManager, null, GlobalBlackboard.getInstance(), null);
        BehaviorTree<AIBlackboard> tree = parser.parse(Gdx.files.internal(TREE), blackboard);
        tree.step();
    }

    private SteeringComponent steering() {
        return entityManager.getComponent(marksman, SteeringComponent.class);
    }

    private boolean wantsToShoot() {
        IntentComponent intent = entityManager.getComponent(marksman, IntentComponent.class);
        return intent != null && intent.wantsToShoot;
    }

    @Test
    void theTreeParsesAtAll() {
        // The cheapest and most valuable assertion here. A typo in the .tree costs the whole unit,
        // silently, and nothing else in the suite would notice.
        stepWithPlayerAt(400);
    }

    @Test
    void theConstantsInThisTestStillMatchTheTree() throws java.io.IOException {
        // Without this the file below could be retuned to, say, 600-900 and every behavioural
        // assertion here would go on testing distances the marksman no longer uses. Reading the
        // numbers back keeps the two in step instead of hoping they stay that way.
        String tree = java.nio.file.Files.readString(java.nio.file.Path.of(TREE));
        java.util.regex.Matcher kite = java.util.regex.Pattern
                .compile("kite\\s+minRange:(\\d+(?:\\.\\d+)?)\\s+maxRange:(\\d+(?:\\.\\d+)?)")
                .matcher(tree);

        assertTrue(kite.find(), "no kite task with explicit ranges found in " + TREE);
        org.junit.jupiter.api.Assertions.assertEquals(MIN_RANGE, Float.parseFloat(kite.group(1)), 0.001f,
                "MIN_RANGE here no longer matches the tree");
        org.junit.jupiter.api.Assertions.assertEquals(MAX_RANGE, Float.parseFloat(kite.group(2)), 0.001f,
                "MAX_RANGE here no longer matches the tree");
    }

    @Test
    void itBacksAwayWhenThePlayerGetsTooClose() {
        stepWithPlayerAt(MIN_RANGE - 100);

        assertInstanceOf(Flee.class, steering().behavior,
                "inside minRange the marksman must retreat, not stand and trade");
        assertTrue(wantsToShoot(), "it retreats while firing — kite and shoot run in parallel");
    }

    @Test
    void itClosesInWhenThePlayerIsTooFarButStillVisible() {
        stepWithPlayerAt(MAX_RANGE + 100);

        assertInstanceOf(Seek.class, steering().behavior,
                "beyond maxRange it must reposition towards the player");
        assertTrue(wantsToShoot());
    }

    @Test
    void itHoldsPositionInsideItsBand() {
        stepWithPlayerAt((MIN_RANGE + MAX_RANGE) / 2f);

        assertNull(steering().behavior, "in the sweet spot KiteAction stops the unit");
        assertTrue(wantsToShoot(), "standing still is the point — it is shooting");
    }

    @Test
    void itDoesNotFireAtAPlayerItCannotSee() {
        // CanSeePlayer gates the whole branch on detectRange. This is the assertion that would have
        // caught the old detectRange of 150 inherited from templates/ai/passive_wander.json, which
        // sat far below the firing band.
        stepWithPlayerAt(DETECT_RANGE + 200);

        assertFalse(wantsToShoot(), "out of detection range it must not shoot");
        assertFalse(steering().behavior instanceof Flee, "and it must not react to an unseen player");
        assertFalse(steering().behavior instanceof Seek);
    }

    @Test
    void theSpeedCeilingIsRealAndWorthKnowing() {
        // Not a defect, a documented limit: with baseSpeed 100 and speedMultiplier 1.3 the marksman
        // retreats at 130 while the player runs at 260 (templates/movement/player_standard.json).
        // So "flees" means "gives ground under fire", never "escapes". Asserted so that a future
        // change to either number surfaces the trade-off instead of quietly breaking the fantasy.
        stepWithPlayerAt(MIN_RANGE - 100);

        float retreatSpeed = steering().maxLinearSpeed;
        assertTrue(retreatSpeed > 100f, "kiting should be faster than its walk, or it is pointless");
        assertTrue(retreatSpeed < 260f,
                "if this ever exceeds the player's 260 the marksman becomes uncatchable — intended?");
    }

    @Test
    void theTreeReachesForNoMapAndSurvivesIt() {
        // KiteAction consults blackboard.map to avoid fleeing into a wall, and the blackboard here
        // carries none. Guards the null branch, because a crash there would only ever show up in
        // gameplay, on the frame a cornered marksman is pushed.
        stepWithPlayerAt(MIN_RANGE - 200);

        assertInstanceOf(Flee.class, steering().behavior);
    }
}
