package pl.shooter.engine.ecs.components;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import pl.shooter.engine.config.JsonService;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers how the declaration in a prefab or template turns into a {@link SoundComponent}.
 * <p>
 * Worth pinning down because the failure is quiet: a shape the mapper cannot read makes
 * {@code ConfigMapper} log one line and return {@code null}, and the entity silently ends up without
 * the component.
 */
class SoundComponentMappingTest {

    private static final String HIT = "assets/audio/entities/enemies/zombie/hit.wav";
    private static final String DEATH = "assets/audio/entities/enemies/zombie/death.wav";

    private final ObjectMapper mapper = JsonService.getMapper();

    private SoundComponent map(Object declaration) {
        return mapper.convertValue(declaration, SoundComponent.class);
    }

    @Test
    void readsActionsWithTheirVariants() {
        SoundComponent component = map(Map.of("actions", Map.of(
                "HIT", Map.of("paths", List.of(HIT)),
                "DEATH", Map.of("paths", List.of(DEATH)))));

        assertEquals(2, component.actions.size());
        assertEquals(HIT, component.pick(SoundComponent.Action.HIT));
        assertEquals(DEATH, component.pick(SoundComponent.Action.DEATH));
    }

    @Test
    void readsSeveralVariantsOfOneAction() {
        SoundComponent component = map(Map.of("actions", Map.of(
                "HIT", Map.of("paths", List.of("a.wav", "b.wav", "c.wav")))));

        assertEquals(3, component.actions.get(SoundComponent.Action.HIT).paths.size());
    }

    @Test
    void readsPitchVariation() {
        SoundComponent component = map(Map.of("actions", Map.of(
                "HIT", Map.of("paths", List.of(HIT), "pitchVariation", 0.08))));

        assertEquals(0.08f, component.definition(SoundComponent.Action.HIT).pitchVariation, 0.0001f);
    }

    @Test
    void pitchVariationDefaultsToNone() {
        // Declaring only paths must leave playback exactly as recorded.
        SoundComponent component = map(Map.of("actions", Map.of(
                "HIT", Map.of("paths", List.of(HIT)))));

        assertEquals(1f, component.definition(SoundComponent.Action.HIT).rollPitch(), 0f);
    }

    @Test
    void anUndeclaredActionPlaysNothing() {
        SoundComponent component = map(Map.of("actions", Map.of(
                "HIT", Map.of("paths", List.of(HIT)))));

        assertNull(component.pick(SoundComponent.Action.DEATH));
    }

    @Test
    void anUnknownActionNameIsRejectedRatherThanIgnored() {
        // SCREAM is not in Action. Jackson refusing it is what makes the mistake visible at all — but it
        // costs the whole prefab, which is why entity.schema.json now constrains the action names too.
        // This used to be spelled IDLE, back when that name was the live example of a missing action.
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> map(Map.of("actions", Map.of("SCREAM", Map.of("paths", List.of("s.wav"))))));

        assertTrue(thrown.getMessage().contains("SCREAM"), thrown.getMessage());
    }

    @Test
    void theOldFlatShapeNoLongerMaps() {
        // The format was broken on purpose instead of teaching the code to accept both: the engine is
        // still being built, so the config files were rewritten. Nothing should silently fall back.
        SoundComponent component = map(Map.of("soundPaths", Map.of("HIT", HIT)));

        assertTrue(component.actions.isEmpty(), "the old soundPaths shape must not populate actions");
    }
}
