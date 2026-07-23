package pl.shooter.tools.inspector.scanner;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SchemaScannerTest {

    @Test
    void stripsSuffixSortsAndSkipsNonSchemaFiles(@TempDir Path projectRoot) throws IOException {

        Path schemaRoot = projectRoot.resolve("docs/schemas");
        Files.createDirectories(schemaRoot);
        Files.writeString(schemaRoot.resolve("weapon.schema.json"), "{}");
        Files.writeString(schemaRoot.resolve("ammo.schema.json"), "{}");
        Files.writeString(schemaRoot.resolve("notes.txt"), "ignored");

        List<Map<String, String>> schemas = SchemaScanner.scan(projectRoot, schemaRoot);

        assertEquals(
                List.of("ammo", "weapon"),
                schemas.stream().map(s -> s.get("name")).toList()
        );
        assertEquals(
                "docs/schemas/ammo.schema.json",
                schemas.get(0).get("file")
        );
    }

    @Test
    void returnsEmptyWhenSchemaDirMissing(@TempDir Path projectRoot) {

        List<Map<String, String>> schemas =
                SchemaScanner.scan(projectRoot, projectRoot.resolve("docs/schemas"));

        assertEquals(List.of(), schemas);
    }
}
