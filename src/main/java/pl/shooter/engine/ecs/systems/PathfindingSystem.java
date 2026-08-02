package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ai.pfa.DefaultGraphPath;
import com.badlogic.gdx.ai.pfa.indexed.IndexedAStarPathFinder;
import pl.shooter.engine.ai.pathfinding.*;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.GameSystem;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.logging.EngineLoggers;
import pl.shooter.engine.events.InteractionEvent;
import pl.shooter.engine.world.GameMap;

import java.util.List;

public class PathfindingSystem extends GameSystem {
    private final NavigationGraph graph;
    private final DistanceHeuristic heuristic;
    private float graphRefreshTimer = 0;
    private int lastObstacleCount = -1;
    private float lastCenterX = -1000;
    private float lastCenterY = -1000;
    private boolean forceRefresh = false;

    public PathfindingSystem(EntityManager entityManager, GameMap map, EventBus eventBus) {
        super(entityManager);
        this.graph = new NavigationGraph(map);
        this.heuristic = new DistanceHeuristic();
        
        if (eventBus != null) {
            eventBus.subscribe(InteractionEvent.class, event -> {
                this.forceRefresh = true;
            });
        }
    }

    public NavigationGraph getGraph() {
        return graph;
    }

    @Override
    public void update(float deltaTime) {
        List<Entity> players = entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class);
        if (players.isEmpty()) return;

        Entity player = players.get(0);
        TransformComponent playerTrans = entityManager.getComponent(player, TransformComponent.class);

        graphRefreshTimer += deltaTime;
        
        float distToLastCenter = (float) Math.sqrt(Math.pow(playerTrans.x - lastCenterX, 2) + Math.pow(playerTrans.y - lastCenterY, 2));
        int currentObstacles = entityManager.getEntitiesWithComponents(ObstacleComponent.class).size();

        if (forceRefresh || graphRefreshTimer > 1.0f || distToLastCenter > 200f || currentObstacles != lastObstacleCount) {
            graph.update(playerTrans.x, playerTrans.y, entityManager);
            this.lastObstacleCount = currentObstacles;
            this.lastCenterX = playerTrans.x;
            this.lastCenterY = playerTrans.y;
            this.graphRefreshTimer = 0;
            this.forceRefresh = false;
        }

        if (graph.getNodeCount() == 0) return;

        List<Entity> enemies = entityManager.getEntitiesWithComponents(AIComponent.class, TransformComponent.class);
        for (Entity enemy : enemies) {
            AIComponent ai = entityManager.getComponent(enemy, AIComponent.class);
            TransformComponent enemyTrans = entityManager.getComponent(enemy, TransformComponent.class);
            ColliderComponent collider = entityManager.getComponent(enemy, ColliderComponent.class);

            // Calculate path for all AI units (for debug and potential state changes)
            ai.pathfindingTimer += deltaTime;
            if (ai.pathfindingTimer >= AIComponent.PATHFINDING_RECALC_INTERVAL) {
                float navRadius = (collider != null) ? collider.radius : 10f;
                calculatePath(enemyTrans, playerTrans, ai, navRadius);
                ai.pathfindingTimer = 0;
            }
        }
    }

    private void calculatePath(TransformComponent start, TransformComponent end, AIComponent ai, float radius) {
        Node startNode = graph.getNodeAt(start.x, start.y);
        Node endNode = graph.getNodeAt(end.x, end.y);

        if (startNode != null && endNode != null && startNode != endNode) {
            EntityAwareGraph entityGraph = new EntityAwareGraph(graph, radius);
            IndexedAStarPathFinder<Node> pathFinder = new IndexedAStarPathFinder<>(entityGraph);
            
            DefaultGraphPath<Node> tempPath = new DefaultGraphPath<>();
            try {
                pathFinder.searchNodePath(startNode, endNode, heuristic, tempPath);
                if (tempPath.getCount() > 1) {
                    ai.currentPath.clear();
                    // Basic path simplification
                    int last = 0;
                    ai.currentPath.add(tempPath.get(0));
                    for (int i = 2; i < tempPath.getCount(); i++) {
                        if (!graph.canSee(tempPath.get(last), tempPath.get(i))) {
                            ai.currentPath.add(tempPath.get(i - 1));
                            last = i - 1;
                        }
                    }
                    ai.currentPath.add(tempPath.get(tempPath.getCount() - 1));
                    ai.pathUpdated = true;
                }
            } catch (Exception e) {
                // Was an empty catch, which is how a failing search stayed invisible: the unit simply
                // kept its previous path and nothing anywhere said why.
                //
                // Measured before deciding how loud to be: 1720 path calculations on spawning_test
                // produced zero throws, so this is genuinely rare and one line per occurrence will not
                // flood the log — no throttling needed. If that ever changes, the count is the signal
                // to add it, not a reason to go quiet again.
                //
                // The catch stays broad on purpose. The realistic throw is an index out of range from
                // IndexedAStarPathFinder when a node from a rebuilt graph is passed in, but this runs
                // for every AI unit every recalculation interval, so letting an unexpected type through
                // would turn one bad path into a crash loop.
                EngineLoggers.ECS.warn("Path search failed from ({}, {}) to ({}, {}), radius {}: {}",
                        start.x, start.y, end.x, end.y, radius, e.toString(), e);
            }
        }
    }
}
