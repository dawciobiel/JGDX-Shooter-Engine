package pl.shooter.engine.ecs.systems;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.models.RenderingConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.AIComponent;
import pl.shooter.engine.ecs.components.ColliderComponent;
import pl.shooter.engine.ecs.components.DamageRequest;
import pl.shooter.engine.ecs.components.HealthComponent;
import pl.shooter.engine.ecs.components.PlayerComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.ShootEvent;
import pl.shooter.engine.world.GameMap;

class CombatSystemTest {
    private EntityManager entityManager;
    private EventBus eventBus;
    private EntityFactory entityFactory;
    private ConfigService configService;
    private PrefabService prefabService;
    private GameMap map;
    private RenderingConfig renderingConfig;
    private CombatSystem combatSystem;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
        eventBus = new EventBus();
        entityFactory = mock(EntityFactory.class);
        configService = mock(ConfigService.class);
        prefabService = mock(PrefabService.class);
        map = mock(GameMap.class);
        renderingConfig = new RenderingConfig();

        EngineConfig engineConfig = new EngineConfig();
        engineConfig.combat = new EngineConfig.CombatConfig();
        engineConfig.combat.minEmptyClickDelay = 0.1f;
        when(configService.getEngineConfig()).thenReturn(engineConfig);

        combatSystem = new CombatSystem(entityManager, eventBus, entityFactory, configService, prefabService, map, renderingConfig);
    }

    @Test
    void testLightningGunChainLogic() {
        Entity shooter = entityManager.createEntity();
        entityManager.addComponent(shooter, new PlayerComponent());
        entityManager.addComponent(shooter, new TransformComponent(0, 0));
        WeaponComponent weapon = new WeaponComponent();
        weapon.attackType = WeaponComponent.AttackType.LIGHTNING;
        weapon.maxRange = 100f;
        weapon.chainRadius = 100f;
        weapon.maxChainTargets = 2;
        weapon.fireModes = new HashMap<>(Map.of("damage", "10"));
        entityManager.addComponent(shooter, weapon);

        Entity enemy1 = entityManager.createEntity();
        entityManager.addComponent(enemy1, new AIComponent());
        entityManager.addComponent(enemy1, new HealthComponent(100));
        entityManager.addComponent(enemy1, new TransformComponent(50, 0));
        entityManager.addComponent(enemy1, new ColliderComponent(10));

        Entity enemy2 = entityManager.createEntity();
        entityManager.addComponent(enemy2, new AIComponent());
        entityManager.addComponent(enemy2, new HealthComponent(100));
        entityManager.addComponent(enemy2, new TransformComponent(100, 0));
        entityManager.addComponent(enemy2, new ColliderComponent(10));

        Entity enemy3 = entityManager.createEntity();
        entityManager.addComponent(enemy3, new AIComponent());
        entityManager.addComponent(enemy3, new HealthComponent(100));
        entityManager.addComponent(enemy3, new TransformComponent(300, 0)); 
        entityManager.addComponent(enemy3, new ColliderComponent(10));

        when(map.isWalkable(anyFloat(), anyFloat())).thenReturn(true);

        eventBus.publish(new ShootEvent(shooter, 50, 0, "lightning_gun"));

        assertTrue(entityManager.hasComponent(enemy1, DamageRequest.class));
        assertTrue(entityManager.hasComponent(enemy2, DamageRequest.class));
        assertFalse(entityManager.hasComponent(enemy3, DamageRequest.class));
    }

    @Test
    void testLightningScratchIsResetBetweenShots() {
        // Guards the reused already-hit scratch set in fireLightning: a second shot must
        // not inherit the first shot's set, or the chain would skip previously-hit targets.
        Entity shooter = entityManager.createEntity();
        entityManager.addComponent(shooter, new PlayerComponent());
        entityManager.addComponent(shooter, new TransformComponent(0, 0));
        WeaponComponent weapon = new WeaponComponent();
        weapon.attackType = WeaponComponent.AttackType.LIGHTNING;
        weapon.maxRange = 100f;
        weapon.chainRadius = 100f;
        weapon.maxChainTargets = 2;
        weapon.fireModes = new HashMap<>(Map.of("damage", "10"));
        entityManager.addComponent(shooter, weapon);

        Entity enemy1 = entityManager.createEntity();
        entityManager.addComponent(enemy1, new AIComponent());
        entityManager.addComponent(enemy1, new HealthComponent(100));
        entityManager.addComponent(enemy1, new TransformComponent(50, 0));
        entityManager.addComponent(enemy1, new ColliderComponent(10));

        Entity enemy2 = entityManager.createEntity();
        entityManager.addComponent(enemy2, new AIComponent());
        entityManager.addComponent(enemy2, new HealthComponent(100));
        entityManager.addComponent(enemy2, new TransformComponent(100, 0));
        entityManager.addComponent(enemy2, new ColliderComponent(10));

        when(map.isWalkable(anyFloat(), anyFloat())).thenReturn(true);

        // First shot: primary hits enemy1, chain reaches enemy2.
        eventBus.publish(new ShootEvent(shooter, 50, 0, "lightning_gun"));
        assertTrue(entityManager.hasComponent(enemy1, DamageRequest.class));
        assertTrue(entityManager.hasComponent(enemy2, DamageRequest.class));

        // Simulate DamageSystem consuming the requests.
        entityManager.removeComponent(enemy1, DamageRequest.class);
        entityManager.removeComponent(enemy2, DamageRequest.class);

        // Second shot must hit both again — the chain only reaches enemy2 if the
        // already-hit scratch was cleared for this shot.
        eventBus.publish(new ShootEvent(shooter, 50, 0, "lightning_gun"));
        assertTrue(entityManager.hasComponent(enemy1, DamageRequest.class));
        assertTrue(entityManager.hasComponent(enemy2, DamageRequest.class),
                "Chain target must be hit again on the second shot (scratch set must reset between shots)");
    }

    @Test
    void testLightningGunWallObstacle() {
        Entity shooter = entityManager.createEntity();
        entityManager.addComponent(shooter, new PlayerComponent());
        entityManager.addComponent(shooter, new TransformComponent(0, 0));
        WeaponComponent weapon = new WeaponComponent();
        weapon.attackType = WeaponComponent.AttackType.LIGHTNING;
        weapon.maxRange = 100f;
        weapon.fireModes = new HashMap<>(Map.of("damage", "10"));
        entityManager.addComponent(shooter, weapon);

        Entity target = entityManager.createEntity();
        entityManager.addComponent(target, new AIComponent());
        entityManager.addComponent(target, new HealthComponent(100));
        entityManager.addComponent(target, new TransformComponent(50, 0));
        entityManager.addComponent(target, new ColliderComponent(10));

        when(map.isWalkable(anyFloat(), anyFloat())).thenAnswer(invocation -> {
            float x = invocation.getArgument(0);
            return x < 25;
        });

        eventBus.publish(new ShootEvent(shooter, 50, 0, "lightning_gun"));

        assertFalse(entityManager.hasComponent(target, DamageRequest.class));
    }

    @Test
    void testLightningGunNoSelfHit() {
        Entity shooter = entityManager.createEntity();
        entityManager.addComponent(shooter, new PlayerComponent());
        entityManager.addComponent(shooter, new TransformComponent(0, 0));
        entityManager.addComponent(shooter, new HealthComponent(100));
        WeaponComponent weapon = new WeaponComponent();
        weapon.attackType = WeaponComponent.AttackType.LIGHTNING;
        weapon.maxRange = 100f;
        weapon.chainRadius = 100f;
        weapon.maxChainTargets = 5;
        weapon.fireModes = new HashMap<>(Map.of("damage", "10"));
        entityManager.addComponent(shooter, weapon);

        Entity target = entityManager.createEntity();
        entityManager.addComponent(target, new AIComponent());
        entityManager.addComponent(target, new HealthComponent(100));
        entityManager.addComponent(target, new TransformComponent(20, 0));
        entityManager.addComponent(target, new ColliderComponent(10));

        when(map.isWalkable(anyFloat(), anyFloat())).thenReturn(true);

        eventBus.publish(new ShootEvent(shooter, 20, 0, "lightning_gun"));

        assertTrue(entityManager.hasComponent(target, DamageRequest.class));
        assertFalse(entityManager.hasComponent(shooter, DamageRequest.class));
    }

    @Test
    void testLightningGunChainToCorpse() {
        Entity shooter = entityManager.createEntity();
        entityManager.addComponent(shooter, new PlayerComponent());
        entityManager.addComponent(shooter, new TransformComponent(0, 0));
        WeaponComponent weapon = new WeaponComponent();
        weapon.attackType = WeaponComponent.AttackType.LIGHTNING;
        weapon.maxRange = 100f;
        weapon.chainRadius = 100f;
        weapon.maxChainTargets = 5;
        weapon.fireModes = new HashMap<>(Map.of("damage", "10"));
        entityManager.addComponent(shooter, weapon);

        Entity target1 = entityManager.createEntity();
        entityManager.addComponent(target1, new AIComponent());
        entityManager.addComponent(target1, new HealthComponent(100));
        entityManager.addComponent(target1, new TransformComponent(50, 0));
        entityManager.addComponent(target1, new ColliderComponent(10));

        Entity target2 = entityManager.createEntity();
        entityManager.addComponent(target2, new AIComponent());
        HealthComponent h2 = new HealthComponent(100);
        h2.isDead = true; 
        entityManager.addComponent(target2, h2);
        entityManager.addComponent(target2, new TransformComponent(80, 0));
        entityManager.addComponent(target2, new ColliderComponent(10));

        when(map.isWalkable(anyFloat(), anyFloat())).thenReturn(true);

        eventBus.publish(new ShootEvent(shooter, 50, 0, "lightning_gun"));

        assertTrue(entityManager.hasComponent(target1, DamageRequest.class));
        assertTrue(entityManager.hasComponent(target2, DamageRequest.class));
    }
}
