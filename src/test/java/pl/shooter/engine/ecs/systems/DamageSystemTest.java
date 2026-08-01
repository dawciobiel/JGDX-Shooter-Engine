package pl.shooter.engine.ecs.systems;

import com.badlogic.gdx.graphics.Color;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.models.GameplayConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.EntityRole;
import pl.shooter.engine.ecs.components.*;
import pl.shooter.engine.events.DeathEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.ScoreEvent;
import pl.shooter.engine.events.HitEvent;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DamageSystemTest {

    private EntityManager entityManager;
    private EventBus eventBus;
    private EntityFactory entityFactory;
    private ConfigService configService;
    private GameplayConfig gameplayConfig;
    private DamageSystem damageSystem;

    @BeforeEach
    void setUp() {
        entityManager = mock(EntityManager.class);
        eventBus = mock(EventBus.class);
        entityFactory = mock(EntityFactory.class);
        configService = mock(ConfigService.class);
        gameplayConfig = new GameplayConfig();
        EngineConfig engineConfig = new EngineConfig();
        
        when(configService.getGameplayConfig()).thenReturn(gameplayConfig);
        when(configService.getEngineConfig()).thenReturn(engineConfig);
        
        damageSystem = new DamageSystem(entityManager, eventBus, entityFactory, gameplayConfig, configService);
    }

    @Test
    void testDamageProcessing() {
        Entity victim = new Entity(1);
        HealthComponent health = new HealthComponent(100f);
        DamageRequest request = new DamageRequest(99, 30);
        
        when(entityManager.getEntitiesWithComponents(DamageRequest.class))
                .thenReturn(Collections.singletonList(victim));
        when(entityManager.getComponent(victim, HealthComponent.class)).thenReturn(health);
        when(entityManager.getComponent(victim, DamageRequest.class)).thenReturn(request);
        
        damageSystem.update(0.016f);
        
        assertEquals(70f, health.hp);
        assertTrue(health.hitFlashTimer > 0);
        verify(eventBus).publish(any(HitEvent.class));
        verify(entityManager).removeComponent(victim, DamageRequest.class);
    }

    @Test
    void testEntityDeath() {
        Entity victim = new Entity(1);
        HealthComponent health = new HealthComponent(20f);
        DamageRequest request = new DamageRequest(99, 30); // More damage than HP
        
        TransformComponent t = new TransformComponent(100, 100);
        AnimationComponent anim = new AnimationComponent();
        
        when(entityManager.getEntitiesWithComponents(DamageRequest.class))
                .thenReturn(Collections.singletonList(victim));
        when(entityManager.getComponent(victim, HealthComponent.class)).thenReturn(health);
        when(entityManager.getComponent(victim, DamageRequest.class)).thenReturn(request);
        when(entityManager.getComponent(victim, TransformComponent.class)).thenReturn(t);
        when(entityManager.getComponent(victim, AnimationComponent.class)).thenReturn(anim);
        
        damageSystem.update(0.016f);
        
        assertTrue(health.hp <= 0);
        assertTrue(health.isDead);
        assertEquals(AnimationComponent.State.DIE, anim.currentState);
        verify(eventBus).publish(any(DeathEvent.class));
        
        // Check component removal
        verify(entityManager).removeComponent(victim, AIComponent.class);
        verify(entityManager).removeComponent(victim, ColliderComponent.class);
    }

    @Test
    void testInvinciblePlayer() {
        Entity player = new Entity(1);
        HealthComponent health = new HealthComponent(100f);
        DamageRequest request = new DamageRequest(99, 30);
        
        PlayerComponent pc = new PlayerComponent();
        pc.invincible = true;

        when(entityManager.getEntitiesWithComponents(DamageRequest.class))
                .thenReturn(Collections.singletonList(player));
        when(entityManager.getComponent(player, HealthComponent.class)).thenReturn(health);
        when(entityManager.getComponent(player, DamageRequest.class)).thenReturn(request);
        when(entityManager.hasComponent(player, PlayerComponent.class)).thenReturn(true);
        when(entityManager.getComponent(player, PlayerComponent.class)).thenReturn(pc);

        damageSystem.update(0.016f);
        
        assertEquals(100f, health.hp, "Invincible player should not take damage");
    }

    @Test
    void testScoringOnDeath() {
        Entity victim = new Entity(1);
        Entity attacker = new Entity(99);
        HealthComponent victimHealth = new HealthComponent(10f);
        DamageRequest request = new DamageRequest(99, 20);
        
        when(entityManager.getEntitiesWithComponents(DamageRequest.class))
                .thenReturn(Collections.singletonList(victim));
        when(entityManager.getComponent(victim, HealthComponent.class)).thenReturn(victimHealth);
        when(entityManager.getComponent(victim, DamageRequest.class)).thenReturn(request);
        
        // Attacker is player
        when(entityManager.getEntityById(99)).thenReturn(attacker);
        when(entityManager.hasComponent(attacker, PlayerComponent.class)).thenReturn(true);
        
        // Player entity for score update
        Entity player = attacker;
        ScoreComponent score = new ScoreComponent();
        when(entityManager.getEntitiesWithComponents(PlayerComponent.class, ScoreComponent.class))
                .thenReturn(Collections.singletonList(player));
        when(entityManager.getComponent(player, ScoreComponent.class)).thenReturn(score);
        
        damageSystem.update(0.016f);
        
        assertEquals(100, score.score);
        assertEquals(1, score.kills);
        verify(eventBus).publish(any(ScoreEvent.class));
    }

    @Test
    void testScoringUsesPerEnemyScoreValue() {
        Entity victim = new Entity(1);
        Entity attacker = new Entity(99);
        HealthComponent victimHealth = new HealthComponent(10f);
        DamageRequest request = new DamageRequest(99, 20);

        ScoreValueComponent bounty = new ScoreValueComponent();
        bounty.value = 250;

        when(entityManager.getEntitiesWithComponents(DamageRequest.class))
                .thenReturn(Collections.singletonList(victim));
        when(entityManager.getComponent(victim, HealthComponent.class)).thenReturn(victimHealth);
        when(entityManager.getComponent(victim, DamageRequest.class)).thenReturn(request);
        when(entityManager.getComponent(victim, ScoreValueComponent.class)).thenReturn(bounty);
        when(entityManager.getEntityById(99)).thenReturn(attacker);
        when(entityManager.hasComponent(attacker, PlayerComponent.class)).thenReturn(true);

        Entity player = attacker;
        ScoreComponent score = new ScoreComponent();
        when(entityManager.getEntitiesWithComponents(PlayerComponent.class, ScoreComponent.class))
                .thenReturn(Collections.singletonList(player));
        when(entityManager.getComponent(player, ScoreComponent.class)).thenReturn(score);

        damageSystem.update(0.016f);

        assertEquals(250, score.score, "Kill should award the victim's ScoreValue, not the default");
        assertEquals(1, score.kills);
    }

    @Test
    void testScorePopupShownOnKillWhenEnabled() {
        Entity victim = new Entity(1);
        Entity attacker = new Entity(99);
        HealthComponent victimHealth = new HealthComponent(10f);
        DamageRequest request = new DamageRequest(99, 20);
        TransformComponent t = new TransformComponent(100, 100);

        gameplayConfig.showScorePopup = true;

        when(entityManager.getEntitiesWithComponents(DamageRequest.class))
                .thenReturn(Collections.singletonList(victim));
        when(entityManager.getComponent(victim, HealthComponent.class)).thenReturn(victimHealth);
        when(entityManager.getComponent(victim, DamageRequest.class)).thenReturn(request);
        when(entityManager.getComponent(victim, TransformComponent.class)).thenReturn(t);
        when(entityManager.getEntityById(99)).thenReturn(attacker);
        when(entityManager.hasComponent(attacker, PlayerComponent.class)).thenReturn(true);
        Entity player = attacker;
        ScoreComponent score = new ScoreComponent();
        when(entityManager.getEntitiesWithComponents(PlayerComponent.class, ScoreComponent.class))
                .thenReturn(Collections.singletonList(player));
        when(entityManager.getComponent(player, ScoreComponent.class)).thenReturn(score);

        damageSystem.update(0.016f);

        // killScore = defaultKillScore (100), popup at the victim position.
        verify(entityFactory).createScorePopup(eq(100f), eq(100f), eq(100), any());
    }

    @Test
    void testScorePopupNotShownWhenDisabled() {
        Entity victim = new Entity(1);
        Entity attacker = new Entity(99);
        HealthComponent victimHealth = new HealthComponent(10f);
        DamageRequest request = new DamageRequest(99, 20);
        TransformComponent t = new TransformComponent(100, 100);

        gameplayConfig.showScorePopup = false;

        when(entityManager.getEntitiesWithComponents(DamageRequest.class))
                .thenReturn(Collections.singletonList(victim));
        when(entityManager.getComponent(victim, HealthComponent.class)).thenReturn(victimHealth);
        when(entityManager.getComponent(victim, DamageRequest.class)).thenReturn(request);
        when(entityManager.getComponent(victim, TransformComponent.class)).thenReturn(t);
        when(entityManager.getEntityById(99)).thenReturn(attacker);
        when(entityManager.hasComponent(attacker, PlayerComponent.class)).thenReturn(true);
        Entity player = attacker;
        ScoreComponent score = new ScoreComponent();
        when(entityManager.getEntitiesWithComponents(PlayerComponent.class, ScoreComponent.class))
                .thenReturn(Collections.singletonList(player));
        when(entityManager.getComponent(player, ScoreComponent.class)).thenReturn(score);

        damageSystem.update(0.016f);

        verify(entityFactory, never()).createScorePopup(anyFloat(), anyFloat(), anyInt(), any());
    }

    @Test
    void testLootDropDefaultAmmoMatchesKillingWeapon() {
        Entity victim = new Entity(1);
        Entity attacker = new Entity(99);
        HealthComponent victimHealth = new HealthComponent(10f);
        DamageRequest request = new DamageRequest(99, 20);
        TransformComponent t = new TransformComponent(100, 100);

        WeaponComponent weapon = new WeaponComponent();
        weapon.ammoId = "9mm_regular";

        gameplayConfig.enemyDropChance = 1.0f;  // always drop (random() < 1.0 is always true)
        gameplayConfig.healthDropChance = 0.0f; // isolate the ammo path (no health interference)

        when(entityManager.getEntitiesWithComponents(DamageRequest.class))
                .thenReturn(Collections.singletonList(victim));
        when(entityManager.getComponent(victim, HealthComponent.class)).thenReturn(victimHealth);
        when(entityManager.getComponent(victim, DamageRequest.class)).thenReturn(request);
        when(entityManager.getComponent(victim, TransformComponent.class)).thenReturn(t);
        when(entityManager.getEntityById(99)).thenReturn(attacker);
        when(entityManager.hasComponent(attacker, PlayerComponent.class)).thenReturn(true);
        when(entityManager.getComponent(attacker, WeaponComponent.class)).thenReturn(weapon);

        damageSystem.update(0.016f);

        verify(entityFactory).instantiate(EntityRole.PICKUP,
                "assets/entities/prefabs/PICKUP_9mm_std/config.json", 100f, 100f);
    }

    @Test
    void testLootDropHealthChanceTakesPriorityOverAmmo() {
        Entity victim = new Entity(1);
        Entity attacker = new Entity(99);
        HealthComponent victimHealth = new HealthComponent(10f);
        DamageRequest request = new DamageRequest(99, 20);
        TransformComponent t = new TransformComponent(100, 100);

        WeaponComponent weapon = new WeaponComponent();
        weapon.ammoId = "9mm_regular";

        gameplayConfig.healthDropChance = 1.0f; // always drop health
        gameplayConfig.enemyDropChance = 1.0f;  // ammo would also drop, but health is checked first

        when(entityManager.getEntitiesWithComponents(DamageRequest.class))
                .thenReturn(Collections.singletonList(victim));
        when(entityManager.getComponent(victim, HealthComponent.class)).thenReturn(victimHealth);
        when(entityManager.getComponent(victim, DamageRequest.class)).thenReturn(request);
        when(entityManager.getComponent(victim, TransformComponent.class)).thenReturn(t);
        when(entityManager.getEntityById(99)).thenReturn(attacker);
        when(entityManager.hasComponent(attacker, PlayerComponent.class)).thenReturn(true);
        when(entityManager.getComponent(attacker, WeaponComponent.class)).thenReturn(weapon);

        damageSystem.update(0.016f);

        // Health drops; ammo path is skipped (single pickup per kill).
        verify(entityFactory).instantiate(EntityRole.PICKUP,
                "assets/entities/prefabs/PICKUP_health/config.json", 100f, 100f);
        verify(entityFactory, never()).instantiate(EntityRole.PICKUP,
                "assets/entities/prefabs/PICKUP_9mm_std/config.json", 100f, 100f);
    }

    @Test
    void testLootDropPerEnemyOverrideTakesPrecedence() {
        Entity victim = new Entity(1);
        Entity attacker = new Entity(99);
        HealthComponent victimHealth = new HealthComponent(10f);
        DamageRequest request = new DamageRequest(99, 20);
        TransformComponent t = new TransformComponent(50, 60);

        LootDropComponent drop = new LootDropComponent();
        drop.prefab = "assets/entities/prefabs/PICKUP_energy_std/config.json";
        drop.chance = 1.0f;

        when(entityManager.getEntitiesWithComponents(DamageRequest.class))
                .thenReturn(Collections.singletonList(victim));
        when(entityManager.getComponent(victim, HealthComponent.class)).thenReturn(victimHealth);
        when(entityManager.getComponent(victim, DamageRequest.class)).thenReturn(request);
        when(entityManager.getComponent(victim, TransformComponent.class)).thenReturn(t);
        when(entityManager.getComponent(victim, LootDropComponent.class)).thenReturn(drop);
        when(entityManager.getEntityById(99)).thenReturn(attacker);
        when(entityManager.hasComponent(attacker, PlayerComponent.class)).thenReturn(true);

        damageSystem.update(0.016f);

        verify(entityFactory).instantiate(EntityRole.PICKUP,
                "assets/entities/prefabs/PICKUP_energy_std/config.json", 50f, 60f);
        // Override path must not fall through to the killer's weapon.
        verify(entityManager, never()).getComponent(attacker, WeaponComponent.class);
    }

    @Test
    void testLootDropDisabledDropsNothing() {
        Entity victim = new Entity(1);
        Entity attacker = new Entity(99);
        HealthComponent victimHealth = new HealthComponent(10f);
        DamageRequest request = new DamageRequest(99, 20);
        TransformComponent t = new TransformComponent(100, 100);

        WeaponComponent weapon = new WeaponComponent();
        weapon.ammoId = "9mm_regular";

        gameplayConfig.enemyLootDrop = false; // feature off

        when(entityManager.getEntitiesWithComponents(DamageRequest.class))
                .thenReturn(Collections.singletonList(victim));
        when(entityManager.getComponent(victim, HealthComponent.class)).thenReturn(victimHealth);
        when(entityManager.getComponent(victim, DamageRequest.class)).thenReturn(request);
        when(entityManager.getComponent(victim, TransformComponent.class)).thenReturn(t);
        when(entityManager.getEntityById(99)).thenReturn(attacker);
        when(entityManager.hasComponent(attacker, PlayerComponent.class)).thenReturn(true);
        when(entityManager.getComponent(attacker, WeaponComponent.class)).thenReturn(weapon);

        damageSystem.update(0.016f);

        verify(entityFactory, never()).instantiate(eq(EntityRole.PICKUP), anyString(), anyFloat(), anyFloat());
    }
}
