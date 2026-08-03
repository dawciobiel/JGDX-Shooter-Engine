package pl.shooter.engine.world;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the two fields the loading screen and the map selection screen put on display.
 * <p>
 * {@code LoadingState} names the map being loaded and shows its description, both read from
 * {@code data/config.json} through {@code MapService.getMapInfo}. Neither is required to load a map,
 * so a new map missing them would work perfectly and simply show a blank line — or the raw map id
 * where a title should be. That is not the kind of thing anyone notices in review.
 * <p>
 * The length check exists because the description is rendered wrapped at a fixed width. It is a
 * warning shot rather than a style rule: today's longest is 193 characters
 * ({@code weather_rain_night_test}) and fits, so the ceiling is set with room above that. Something
 * far longer would push the progress bar down the screen, which no test other than a human eye would
 * otherwise catch.
 */
class MapDisplayDetailsTest {

    private static final Path MAPS = Paths.get("assets/world/maps");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * Comfortably above today's longest (193). Not a limit anybody should aim for — it is here to
     * fail loudly if a description ever grows into something the loading screen cannot lay out.
     */
    private static final int DESCRIPTION_LIMIT = 400;

    /** Every map folder holding a {@code data/config.json}, template included: it is copied from. */
    private static List<Path> mapConfigs() throws IOException {
        try (Stream<Path> dirs = Files.list(MAPS)) {
            return dirs.filter(Files::isDirectory)
                    .map(dir -> dir.resolve("data/config.json"))
                    .filter(Files::exists)
                    .sorted()
                    .toList();
        }
    }

    private static String mapId(Path config) {
        return config.getParent().getParent().getFileName().toString();
    }

    @Test
    void everyMapDeclaresANonBlankDisplayName() throws IOException {
        List<String> problems = new ArrayList<>();
        for (Path config : mapConfigs()) {
            JsonNode name = MAPPER.readTree(config.toFile()).path("displayName");
            if (name.isMissingNode() || name.asText("").isBlank()) {
                problems.add(mapId(config) + " has no usable displayName, so the loading screen would "
                             + "fall back to showing the raw map id");
            }
        }
        assertTrue(problems.isEmpty(), "Maps without a display name:\n  " + String.join("\n  ", problems));
    }

    @Test
    void everyMapDeclaresANonBlankDescription() throws IOException {
        List<String> problems = new ArrayList<>();
        for (Path config : mapConfigs()) {
            JsonNode description = MAPPER.readTree(config.toFile()).path("description");
            if (description.isMissingNode() || description.asText("").isBlank()) {
                problems.add(mapId(config) + " has no description, so the loading screen shows a blank "
                             + "line and the menu shows \"(no description)\"");
            }
        }
        assertTrue(problems.isEmpty(), "Maps without a description:\n  " + String.join("\n  ", problems));
    }

    @Test
    void noDescriptionIsLongEnoughToBreakTheLoadingScreenLayout() throws IOException {
        List<String> problems = new ArrayList<>();
        for (Path config : mapConfigs()) {
            String description = MAPPER.readTree(config.toFile()).path("description").asText("");
            if (description.length() > DESCRIPTION_LIMIT) {
                problems.add(mapId(config) + ": " + description.length() + " characters, over the "
                             + DESCRIPTION_LIMIT + " the loading screen is laid out for");
            }
        }
        assertTrue(problems.isEmpty(), "Descriptions too long to display:\n  " + String.join("\n  ", problems));
    }

    @Test
    void theSchemaStillDeclaresBothFields() throws IOException {
        // Both are in map.schema.json today, and that file sets additionalProperties: false — so if
        // either declaration were dropped, every map config would fail validation rather than quietly
        // losing the field. Asserted anyway, because that protection only holds while the schema
        // itself is being checked, and the fields are otherwise easy to mistake for decoration.
        JsonNode schema = MAPPER.readTree(Paths.get("docs/schemas/map.schema.json").toFile())
                .path("properties");

        assertTrue(schema.has("displayName"), "map.schema.json no longer declares displayName");
        assertTrue(schema.has("description"), "map.schema.json no longer declares description");
    }
}
