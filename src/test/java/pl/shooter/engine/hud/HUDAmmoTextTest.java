package pl.shooter.engine.hud;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.ecs.Entity;
import pl.shooter.engine.ecs.EntityManager;
import pl.shooter.engine.ecs.components.InventoryComponent;
import pl.shooter.engine.ecs.components.WeaponComponent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the {@code {weapon.ammoText}} placeholder.
 * <p>
 * A blade names an ammunition type it never spends, so its magazine and reserve are both zero for good.
 * Reported as numbers that reads {@code AMMO: 0 / 0} — indistinguishable from an empty, unusable weapon,
 * which is the opposite of the truth.
 * <p>
 * It has to be one placeholder rather than two: the layout composes the label, both counts and the
 * slash into a single string, so substituting only the numbers can never remove {@code "AMMO: "}.
 */
class HUDAmmoTextTest {

    private EntityManager entityManager;
    private HUDTemplateEngine engine;
    private Entity player;
    private InventoryComponent inventory;

    @BeforeEach
    void setUp() {
        entityManager = new EntityManager();
        engine = new HUDTemplateEngine(entityManager);
        player = entityManager.createEntity();
        inventory = new InventoryComponent();
        entityManager.addComponent(player, inventory);
    }

    private void equip(WeaponComponent weapon) {
        inventory.weapons.add(weapon);
        inventory.currentWeaponIndex = inventory.weapons.size() - 1;
    }

    private WeaponComponent firearm() {
        WeaponComponent weapon = new WeaponComponent();
        weapon.id = "glock_17";
        weapon.name = "Glock 17";
        weapon.ammoId = "9mm_regular";
        weapon.magazineSize = 10;
        weapon.magazineAmmo = 7;
        return weapon;
    }

    private WeaponComponent blade() {
        WeaponComponent weapon = new WeaponComponent();
        weapon.id = "machete_karczownik";
        weapon.name = "Maczeta Karczownik";
        weapon.ammoId = "blade";
        weapon.consumesAmmo = false;
        return weapon;
    }

    @Test
    void aFirearmReportsItsMagazineAndReserve() {
        equip(firearm());
        inventory.addAmmo("9mm_regular", 45);

        assertEquals("AMMO: 7 / 45", engine.processTemplate("{weapon.ammoText}", player));
    }

    @Test
    void aBladeReportsNothing() {
        // Not "0 / 0", and not a dash either: there is no ammunition to describe.
        equip(blade());

        assertEquals("", engine.processTemplate("{weapon.ammoText}", player));
    }

    @Test
    void aBladeReportsNothingEvenIfItsAmmoTypeSomehowHasAReserve() {
        // The flag decides, not the count. A stray "blade" pickup must not make a readout appear.
        equip(blade());
        inventory.addAmmo("blade", 12);

        assertEquals("", engine.processTemplate("{weapon.ammoText}", player));
    }

    @Test
    void theNumericPlaceholdersStillWorkForLayoutsThatUseThem() {
        // Kept for backwards compatibility; hud-layout-guide.md documents both.
        equip(firearm());
        inventory.addAmmo("9mm_regular", 45);

        assertEquals("7", engine.processTemplate("{weapon.magazineAmmo}", player));
        assertEquals("45", engine.processTemplate("{weapon.reserveAmmo}", player));
        assertEquals("10", engine.processTemplate("{weapon.maxMagazineAmmo}", player));
    }

    @Test
    void theShippedLayoutUsesTheWholeReadoutRatherThanComposingIt() throws Exception {
        // Guards the fix where it actually takes effect. Composing the line from the numeric
        // placeholders is what produced "AMMO: 0 / 0", and nothing else would notice a revert.
        java.nio.file.Path layout = java.nio.file.Paths.get("assets/data/configs/hud-layout.json");
        if (!java.nio.file.Files.exists(layout)) return;  // running from another working directory

        String json = java.nio.file.Files.readString(layout);
        assertTrue(json.contains("{weapon.ammoText}"), "the shipped layout does not use weapon.ammoText");
        assertTrue(!json.contains("AMMO: {weapon.magazineAmmo}"),
                "the shipped layout still composes the ammo line by hand, so a blade reads AMMO: 0 / 0");
    }

    @Test
    void noWeaponMeansNoReadout() {
        assertEquals("", engine.processTemplate("{weapon.ammoText}", player));
    }
}
