package pl.shooter.engine.ecs.systems;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.config.ConfigService;
import pl.shooter.engine.config.PrefabService;
import pl.shooter.engine.config.models.EngineConfig;
import pl.shooter.engine.config.models.RenderingConfig;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityFactory;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.IntentComponent;
import pl.shooter.engine.ecs.components.InventoryComponent;
import pl.shooter.engine.ecs.components.TransformComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;
import pl.shooter.engine.events.EmptyWeaponEvent;
import pl.shooter.engine.events.EventBus;
import pl.shooter.engine.events.ReloadEvent;
import pl.shooter.engine.events.ShootEvent;
import pl.shooter.engine.world.GameMap;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Covers weapons that name an ammunition type but never deplete it — the knife and the machete, whose
 * ammunition is the blade itself.
 * <p>
 * They could not attack at all. With no {@code magazineSize} declared, {@code magazineAmmo} sat at
 * zero, so {@code magazineAmmo > 0} never held, the shoot branch never ran, and every trigger pull fell
 * through to the empty-click branch instead. Nothing reported it: the click was inaudible because no
 * blade declared {@code emptySound} and there was no default, so a weapon that never worked looked like
 * a weapon nobody had tried.
 * <p>
 * The shared template was no help either — {@code weapon_melee_base.json} declared
 * {@code attackType: "MELEE"}, a value {@code AttackType} does not have, so Jackson refused it,
 * {@code ConfigMapper} returned null and {@code PrefabService} skipped the whole template. It
 * contributed <b>nothing</b>, which is also why the knife kept the 400-unit default {@code maxRange}
 * instead of the 40 the template meant to give it.
 * <p>
 * The fix keeps every weapon the same shape: a blade declares {@code ammoId} like anything else, so
 * what struck a target stays identifiable for statistics, and a separate {@code consumesAmmo: false}
 * says striking uses nothing up.
 */
class CombatSystemAmmolessWeaponTest {

    private EntityManager entityManager;
    private EventBus eventBus;
    private CombatSystem combatSystem;

    private final List<ShootEvent> shots = new ArrayList<>();
    private final List<EmptyWeaponEvent> clicks = new ArrayList<>();
    private final List<ReloadEvent> reloads = new ArrayList<>();

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
        eventBus = new EventBus();

        ConfigService configService = mock(ConfigService.class);
        EngineConfig engineConfig = new EngineConfig();
        engineConfig.combat = new EngineConfig.CombatConfig();
        engineConfig.combat.minEmptyClickDelay = 0.1f;
        when(configService.getEngineConfig()).thenReturn(engineConfig);

        eventBus.subscribe(ShootEvent.class, shots::add);
        eventBus.subscribe(EmptyWeaponEvent.class, clicks::add);
        eventBus.subscribe(ReloadEvent.class, reloads::add);

        combatSystem = new CombatSystem(entityManager, eventBus, mock(EntityFactory.class), configService,
                mock(PrefabService.class), mock(GameMap.class), new RenderingConfig());
    }

    /** A blade, configured as the real prefabs are: an ammo type it never spends, and no magazine. */
    private Entity blade() {
        WeaponComponent weapon = weaponWith("blade", 0, 0);
        weapon.id = "machete_karczownik";
        weapon.consumesAmmo = false;
        return armed(weapon);
    }

    /** A firearm holding {@code inMagazine} rounds. */
    private Entity firearm(int inMagazine) {
        return armed(weaponWith("9mm_regular", 10, inMagazine));
    }

    private WeaponComponent weaponWith(String ammoId, int magazineSize, int magazineAmmo) {
        WeaponComponent weapon = new WeaponComponent();
        weapon.id = "glock_17";
        weapon.ammoId = ammoId;
        weapon.magazineSize = magazineSize;
        weapon.magazineAmmo = magazineAmmo;
        weapon.fireRate = 0.8f;
        return weapon;
    }

    private Entity armed(WeaponComponent weapon) {
        Entity entity = entityManager.createEntity();
        entityManager.addComponent(entity, new IntentComponent());
        entityManager.addComponent(entity, new InventoryComponent());
        // The fire paths read the shooter's position to place the muzzle; a real holder always has one.
        entityManager.addComponent(entity, new TransformComponent());
        entityManager.addComponent(entity, weapon);
        return entity;
    }

    private void pullTrigger(Entity entity) {
        entityManager.getComponent(entity, IntentComponent.class).wantsToShoot = true;
        combatSystem.update(1.0f);
    }

    @Test
    void aBladeCanActuallyAttack() {
        // The regression this closes: before, this produced no shot at all.
        pullTrigger(blade());

        assertEquals(1, shots.size(), "a blade with no ammunition still refused to attack");
    }

    @Test
    void aBladeNeverClicksEmpty() {
        // Passes for a stronger reason than the assertion shows, and the difference is worth stating:
        // with consumesAmmo false the shoot branch is always eligible, so the empty-click branch is
        // unreachable for a blade regardless of the consumesAmmo guard on it. Established by removing
        // that guard and watching this stay green. See CombatSystem for why the guard is kept anyway.
        Entity blade = blade();
        for (int i = 0; i < 5; i++) {
            pullTrigger(blade);
        }

        assertTrue(clicks.isEmpty(), "a weapon that spends no ammunition reported an empty magazine");
    }

    @Test
    void aBladeKeepsAttackingIndefinitely() {
        // consumesAmmo is false, so there is no round count to run down.
        Entity blade = blade();
        for (int i = 0; i < 8; i++) {
            pullTrigger(blade);
        }

        assertEquals(8, shots.size());
    }

    @Test
    void aBladeIgnoresAReloadRequest() {
        // Pinned down rather than fixed, and worth stating because the reason is indirect: startReload
        // requires magazineAmmo < magazineSize, and a blade has both at zero. Note this no longer rests
        // on ammoId being absent — a blade now has one — so if a magazineSize is ever given to a blade,
        // this stops holding and reloading needs its own guard.
        Entity blade = blade();
        entityManager.getComponent(blade, IntentComponent.class).wantsToReload = true;
        combatSystem.update(0.1f);

        assertTrue(reloads.isEmpty(), "a blade started reloading");
        assertFalse(entityManager.getComponent(blade, WeaponComponent.class).isReloading);
    }

    @Test
    void aFirearmWithRoundsStillFires() {
        pullTrigger(firearm(3));

        assertEquals(1, shots.size());
    }

    @Test
    void anEmptyFirearmStillClicksInsteadOfFiring() {
        // The guard must be specific to weapons that spend nothing; an empty magazine is still empty.
        pullTrigger(firearm(0));

        assertTrue(shots.isEmpty(), "an empty firearm fired");
        assertEquals(1, clicks.size(), "an empty firearm did not click");
    }

    @Test
    void anEmptyFirearmWithSpareRoundsStillReloads() {
        Entity firearm = firearm(0);
        entityManager.getComponent(firearm, InventoryComponent.class).addAmmo("9mm_regular", 30);
        entityManager.getComponent(firearm, IntentComponent.class).wantsToReload = true;
        combatSystem.update(0.1f);

        assertEquals(1, reloads.size());
    }
}
