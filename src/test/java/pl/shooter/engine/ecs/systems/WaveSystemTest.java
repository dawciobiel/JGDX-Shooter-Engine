package pl.shooter.engine.ecs.systems;

import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.EntityRole;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.ScoreComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.world.GameMap;

import static org.mockito.Mockito.*;

/**
 * Verifies that wave spawning is gated on {@link GameplayConfig#waveMode}, so that attaching a
 * {@link ScoreComponent} to the player (for scoring) does not, on its own, start survival waves.
 */
class WaveSystemTest {

    private EntityManager entityManager;
    private EntityFactory entityFactory;
    private GameMap map;
    private GameplayConfig config;
    private WaveSystem waveSystem;

    @BeforeEach
    void setUp() {
        entityManager = mock(EntityManager.class);
        entityFactory = mock(EntityFactory.class);
        map = mock(GameMap.class);
        config = new GameplayConfig();
        waveSystem = new WaveSystem(entityManager, entityFactory, map, config);
    }

    @Test
    void doesNotSpawnWhenWaveModeDisabled() {
        config.waveMode = false; // default

        waveSystem.update(100f); // large dt: would spawn if the gate were open

        verify(entityFactory, never()).createEnemy(any(), anyString(), anyFloat(), anyFloat());
        // Gated off before it even looks for the player.
        verify(entityManager, never())
                .getEntitiesWithComponents(PlayerComponent.class, ScoreComponent.class);
    }

    @Test
    void spawnsWhenWaveModeEnabled() {
        config.waveMode = true;

        Entity player = new Entity(1);
        ScoreComponent score = new ScoreComponent();
        TransformComponent playerPos = new TransformComponent(0, 0);

        when(entityManager.getEntitiesWithComponents(PlayerComponent.class, ScoreComponent.class))
                .thenReturn(Collections.singletonList(player));
        when(entityManager.getComponent(player, ScoreComponent.class)).thenReturn(score);
        when(entityManager.getEntitiesWithComponents(PlayerComponent.class, TransformComponent.class))
                .thenReturn(Collections.singletonList(player));
        when(entityManager.getComponent(player, TransformComponent.class)).thenReturn(playerPos);
        when(entityManager.getEntitiesWithComponents(AIComponent.class))
                .thenReturn(Collections.emptyList());
        when(map.isWalkable(anyFloat(), anyFloat())).thenReturn(true);

        waveSystem.update(100f); // exceeds the (scaled) spawn interval

        verify(entityFactory, atLeastOnce())
                .createEnemy(eq(EntityRole.ENEMY), anyString(), anyFloat(), anyFloat());
    }
}
