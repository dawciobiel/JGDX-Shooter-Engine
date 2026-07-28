package pl.shooter.engine.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every JSON Schema in {@code docs/schemas/} has to be readable JSON with unique keys.
 * <p>
 * Schemas are contracts — CLAUDE.md tells contributors to hook them into their IDE — but nothing
 * loads them at runtime and no CI step touched them, so a broken one could sit unnoticed. One did:
 * {@code entity.schema.json} carried two surplus closing braces, which pushed every component from
 * {@code Decision} onwards out of {@code components.properties}, a trailing comma, and a duplicated
 * {@code Weapon} key. It validated nothing at all, silently.
 * <p>
 * Strict duplicate detection is deliberate: it is what catches the duplicated key, which a plain
 * parse would accept (last one wins).
 */
class SchemaFilesParseTest {

    private static Path schemasDir;

    @BeforeAll
    static void locateSchemas() {
        Path candidate = Paths.get("").toAbsolutePath();
        while (candidate != null && !Files.isDirectory(candidate.resolve("docs/schemas"))) {
            candidate = candidate.getParent();
        }
        assertTrue(candidate != null, "could not locate docs/schemas from " + Paths.get("").toAbsolutePath());
        schemasDir = candidate.resolve("docs/schemas");
    }

    @Test
    void everySchemaIsValidJsonWithUniqueKeys() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        mapper.getFactory().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);

        List<Path> schemas;
        try (Stream<Path> files = Files.list(schemasDir)) {
            schemas = files.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
        assertFalse(schemas.isEmpty(), "no schemas found in " + schemasDir);

        List<String> broken = new ArrayList<>();
        for (Path schema : schemas) {
            try {
                mapper.readTree(schema.toFile());
            } catch (Exception e) {
                broken.add("  " + schema.getFileName() + " — " + e.getMessage().split("\n")[0]);
            }
        }

        assertTrue(broken.isEmpty(), () ->
                "%d schema file(s) are not usable:\n%s".formatted(broken.size(), String.join("\n", broken)));
    }
}
